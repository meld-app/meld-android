package app.meld.android.engine

import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import org.w3c.dom.Element
import java.io.File
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.max
import kotlin.math.roundToInt

private fun Element.children(tag: String? = null): List<Element> =
    (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }
        .filter { tag == null || it.tagName == tag }

private fun Element.child(tag: String): Element? = children(tag).firstOrNull()

private fun Element.all(tag: String): List<Element> {
    val nodes = getElementsByTagName(tag)
    return (0 until nodes.length).map { nodes.item(it) as Element }
}

private fun Element.attr(name: String): String? = getAttribute(name).ifEmpty { null }

/** Twips (1/20 point) attribute as points. */
private fun Element.points(name: String): Float? = attr(name)?.toFloatOrNull()?.div(20f)

private fun colorOf(hex: String?): Int? =
    hex?.takeIf { it.length == 6 }?.toIntOrNull(16)?.let { it or 0xFF000000.toInt() }

private data class TextStyle(
    val size: Float = 11f,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val mono: Boolean = false,
    val color: Int = Color.BLACK
) {
    /** Applies the settings found in a <w:rPr> element on top of this style. */
    fun with(rPr: Element?): TextStyle {
        if (rPr == null) return this
        fun flag(tag: String, old: Boolean): Boolean {
            val element = rPr.child(tag) ?: return old
            return element.attr("w:val") !in setOf("0", "false", "none")
        }
        val font = rPr.child("w:rFonts")?.attr("w:ascii")
        return TextStyle(
            size = rPr.child("w:sz")?.attr("w:val")?.toFloatOrNull()?.div(2f) ?: size,
            bold = flag("w:b", bold),
            italic = flag("w:i", italic),
            underline = flag("w:u", underline),
            mono = font?.let { name -> listOf("Consolas", "Courier", "Mono").any { name.contains(it) } } ?: mono,
            color = colorOf(rPr.child("w:color")?.attr("w:val")) ?: color
        )
    }
}

fun wordToPdf(input: File, output: File) {
    ZipFile(input).use { zip ->
        fun xml(path: String): Element? = zip.getEntry(path)?.let { entry ->
            zip.getInputStream(entry).use {
                DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it).documentElement
            }
        }

        val root = requireNotNull(xml("word/document.xml")) { "Not a .docx file" }
        val body = requireNotNull(root.child("w:body")) { "Not a .docx file" }
        val images = xml("word/_rels/document.xml.rels")?.all("Relationship")?.associate {
            val target = it.getAttribute("Target")
            it.getAttribute("Id") to if (target.startsWith("/")) target.drop(1) else "word/$target"
        }.orEmpty()

        val styles = xml("word/styles.xml")
        val styleById = styles?.all("w:style")?.associateBy { it.getAttribute("w:styleId") }.orEmpty()
        val defaults = styles?.child("w:docDefaults")
        val baseText = TextStyle().with(defaults?.all("w:rPr")?.firstOrNull())
        val baseSpacing = defaults?.all("w:spacing")?.firstOrNull()

        /** Style chain for a paragraph style, parents first. */
        fun chain(id: String?): List<Element> {
            val result = mutableListOf<Element>()
            var next = id?.let { styleById[it] }
            while (next != null && next !in result) {
                result.add(0, next)
                next = next.child("w:basedOn")?.attr("w:val")?.let { styleById[it] }
            }
            return result
        }

        // Use the document's own page size and margins (A4 if missing)
        val section = body.child("w:sectPr")
        val size = section?.child("w:pgSz")
        val margin = section?.child("w:pgMar")
        val pageWidth = size?.points("w:w") ?: 595f
        val pageHeight = size?.points("w:h") ?: 842f
        val left = margin?.points("w:left") ?: 50f
        val right = margin?.points("w:right") ?: 50f
        val top = margin?.points("w:top") ?: 50f
        val bottom = pageHeight - (margin?.points("w:bottom") ?: 50f)
        val contentWidth = pageWidth - left - right

        val pdf = PdfDocument()
        try {
            var number = 1
            fun newPage() = pdf.startPage(
                PdfDocument.PageInfo.Builder(pageWidth.roundToInt(), pageHeight.roundToInt(), number++).create()
            )
            var page = newPage()
            var y = top
            var hasContent = false

            fun breakPage() {
                pdf.finishPage(page)
                page = newPage()
                y = top
            }

            fun drawImage(id: String?, x: Float, width: Float) {
                val entry = images[id]?.let { zip.getEntry(it) } ?: return
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                zip.getInputStream(entry).use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                val bitmap = zip.getInputStream(entry).use { BitmapFactory.decodeStream(it, null, options) }
                    ?: return
                val scale = minOf(1f, width / bitmap.width, (bottom - top) / bitmap.height)
                val w = bitmap.width * scale
                val h = bitmap.height * scale
                if (y + h > bottom && y > top) breakPage()
                page.canvas.drawBitmap(bitmap, null, RectF(x, y, x + w, y + h), null)
                y += h + 6f
                bitmap.recycle()
                hasContent = true
            }

            /** Draws one paragraph. [fill] and [bar] paint the background of a table cell. */
            fun drawParagraph(p: Element, x: Float, width: Float, fill: Int? = null, bar: Int? = null) {
                val pPr = p.child("w:pPr")
                val parents = chain(pPr?.child("w:pStyle")?.attr("w:val"))
                var style = baseText
                parents.forEach { style = style.with(it.child("w:rPr")) }

                val spacings = listOfNotNull(baseSpacing) +
                        parents.mapNotNull { it.child("w:pPr")?.child("w:spacing") } +
                        listOfNotNull(pPr?.child("w:spacing"))
                fun spacing(name: String) = spacings.lastOrNull { it.attr(name) != null }?.points(name) ?: 0f
                val lineFactor = spacings.lastOrNull { it.attr("w:line") != null }
                    ?.attr("w:line")?.toFloatOrNull()?.div(240f) ?: 1f

                val text = SpannableStringBuilder()
                val pictures = mutableListOf<String?>()
                if (pPr?.child("w:numPr") != null) text.append("•  ")

                fun addRun(run: Element) {
                    val s = style.with(run.child("w:rPr"))
                    val start = text.length
                    fun read(element: Element) {
                        when (element.tagName) {
                            "w:t" -> text.append(element.textContent)
                            "w:tab" -> text.append("    ")
                            "w:br", "w:cr" -> text.append('\n')
                            "a:blip" -> pictures.add(element.attr("r:embed"))
                            "v:imagedata" -> pictures.add(element.attr("r:id"))
                            "mc:Fallback", "w:rPr" -> Unit
                            else -> element.children().forEach { read(it) }
                        }
                    }
                    run.children().forEach { read(it) }
                    if (text.length == start) return
                    fun span(what: Any) = text.setSpan(what, start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    span(AbsoluteSizeSpan(s.size.roundToInt()))
                    span(ForegroundColorSpan(s.color))
                    span(TypefaceSpan(if (s.mono) "monospace" else "sans-serif"))
                    val face = (if (s.bold) Typeface.BOLD else 0) or (if (s.italic) Typeface.ITALIC else 0)
                    if (face != 0) span(StyleSpan(face))
                    if (s.underline) span(UnderlineSpan())
                }
                fun walk(element: Element) {
                    if (element.tagName == "w:r") addRun(element)
                    else if (element.tagName != "w:pPr") element.children().forEach { walk(it) }
                }
                walk(p)

                val align = when (pPr?.child("w:jc")?.attr("w:val")) {
                    "center" -> Layout.Alignment.ALIGN_CENTER
                    "right", "end" -> Layout.Alignment.ALIGN_OPPOSITE
                    else -> Layout.Alignment.ALIGN_NORMAL
                }
                val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = style.size
                    color = style.color
                }
                y += spacing("w:before")

                if (text.isNotEmpty() || pictures.isEmpty()) {
                    val layout = StaticLayout.Builder
                        .obtain(text, 0, text.length, paint, max(1, width.toInt()))
                        .setAlignment(align)
                        .setLineSpacing(0f, lineFactor)
                        .build()
                    for (line in 0 until layout.lineCount) {
                        val lineTop = layout.getLineTop(line)
                        val height = (layout.getLineBottom(line) - lineTop).toFloat()
                        if (y + height > bottom && y > top) breakPage()
                        val canvas: Canvas = page.canvas
                        if (fill != null) {
                            canvas.drawRect(x - 7f, y, x + width + 7f, y + height, Paint().apply { color = fill })
                        }
                        if (bar != null) {
                            canvas.drawRect(x - 9f, y, x - 7f, y + height, Paint().apply { color = bar })
                        }
                        canvas.save()
                        canvas.translate(x, y - lineTop)
                        canvas.clipRect(0f, lineTop.toFloat(), width, lineTop + height)
                        layout.draw(canvas)
                        canvas.restore()
                        y += height
                    }
                    if (text.isNotBlank()) hasContent = true
                }
                pictures.forEach { drawImage(it, x, width) }
                y += spacing("w:after")
            }

            fun drawBlock(element: Element, x: Float, width: Float) {
                when (element.tagName) {
                    "w:p" -> drawParagraph(element, x, width)
                    "w:tbl" -> {
                        val grid = element.child("w:tblGrid")?.children("w:gridCol")
                            ?.map { it.points("w:w") ?: 1f }.orEmpty()
                        val total = grid.sum().takeIf { it > 0f } ?: 1f
                        val tableWidth = minOf(width, if (grid.isEmpty()) width else total)
                        val bar = colorOf(
                            element.child("w:tblPr")?.child("w:tblBorders")?.child("w:left")?.attr("w:color")
                        )
                        for (row in element.children("w:tr")) {
                            val cells = row.children("w:tc")
                            if (cells.size == 1) {
                                val fill = colorOf(cells[0].child("w:tcPr")?.child("w:shd")?.attr("w:fill"))
                                // Padding above and below the shaded box
                                fun pad() {
                                    if (fill == null) return
                                    if (y + 5f > bottom) breakPage()
                                    page.canvas.drawRect(x, y, x + tableWidth, y + 5f, Paint().apply { color = fill })
                                    if (bar != null) {
                                        page.canvas.drawRect(x, y, x + 2f, y + 5f, Paint().apply { color = bar })
                                    }
                                    y += 5f
                                }
                                pad()
                                cells[0].children("w:p").forEach {
                                    drawParagraph(it, x + 9f, tableWidth - 16f, fill, bar)
                                }
                                pad()
                            } else {
                                // Columns side by side; a row taller than one page is not supported well
                                if (y > bottom - 60f) breakPage()
                                val rowTop = y
                                var rowBottom = y
                                var cellX = x
                                cells.forEachIndexed { index, cell ->
                                    val span = if (grid.size == cells.size) grid[index] / total else 1f / cells.size
                                    val cellWidth = tableWidth * span
                                    y = rowTop
                                    cell.children("w:p").forEach {
                                        drawParagraph(it, cellX + 4f, cellWidth - 8f)
                                    }
                                    rowBottom = max(rowBottom, y)
                                    cellX += cellWidth
                                }
                                y = rowBottom
                            }
                        }
                        y += 8f
                    }
                    "w:sdt" -> element.child("w:sdtContent")?.children()?.forEach { drawBlock(it, x, width) }
                }
            }

            body.children().forEach { drawBlock(it, left, contentWidth) }
            pdf.finishPage(page)
            require(hasContent) { "No readable text or pictures found in this Word file" }
            output.outputStream().use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
    }
}