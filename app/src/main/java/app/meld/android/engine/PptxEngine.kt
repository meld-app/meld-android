package app.meld.android.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import app.meld.android.engine.pptx.PptxCanvasRenderer
import app.meld.android.engine.pptx.PptxFontResolver
import app.meld.android.engine.pptx.PptxOoxmlParser
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.xml.XMLConstants
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Kotlin OOXML `.pptx` processing engine:
 * - Never mutates source `.pptx` archives, inner slide XML, layouts, themes, or media.
 * - Extracts & de-obfuscates embedded fonts (`.odttf`/`.ttf`/`.otf`) and maps unembedded families cleanly.
 * - Converts decks to exact-dimension PDF, PNG/JPG slides, Lecture Handout PDFs, Markdown, TXT, and sanitized `.pptx`.
 */
object PptxEngine {

    private const val MAX_RENDER_IMAGE_SIDE_PX = 2160f
    private const val MAX_HTML_SLIDE_IMAGES = 20

    data class PptxPdfRenderSummary(
        val outputFile: File,
        val slideCount: Int,
        val slideWidthPt: Float,
        val slideHeightPt: Float,
        val embeddedFontsUsed: Int,
        val mappedFonts: Set<String>,
    )

    data class PptxImageExportSummary(
        val outputFile: File,
        val slideCount: Int,
        val exportedSlideCount: Int,
        val resolvedSingleSlide: Int,
        val isZipArchive: Boolean,
        val slideWidthPt: Float,
        val slideHeightPt: Float,
        val embeddedFontsUsed: Int,
        val mappedFonts: Set<String>,
    )

    data class PptxTextExtractSummary(
        val outputFile: File,
        val slideCount: Int,
        val tableCount: Int,
        val noteCount: Int,
        val characterCount: Int,
    )

    data class PptxSanitizeSummary(
        val outputFile: File,
        val slideCount: Int,
        val preservedEntries: Int,
        val strippedNotesCount: Int,
        val strippedCommentsCount: Int,
        val cleanedMetadataFiles: Int,
    )

    fun countSlides(inputFile: File): Int? {
        return PptxOoxmlParser.countSlides(inputFile)
    }

    fun convertPptxToPdf(
        inputFile: File,
        outputFile: File,
        fontCacheDir: File = outputFile.parentFile ?: inputFile.parentFile ?: File("."),
        onProgress: ((Int, Int) -> Unit)? = null,
    ): PptxPdfRenderSummary {
        val presentation = PptxOoxmlParser.parse(inputFile)
        if (presentation.slides.isEmpty()) {
            throw IllegalArgumentException("Presentation contains no readable slides")
        }
        outputFile.parentFile?.mkdirs()

        val pdf = PdfDocument()
        try {
            ZipFile(inputFile).use { zip ->
                PptxFontResolver(fontCacheDir, zip, presentation.embeddedFonts).use { fontResolver ->
                    val totalSlides = presentation.slides.size
                    for (slide in presentation.slides) {
                        onProgress?.invoke(slide.index1Based, totalSlides)
                        val pageW = slide.widthPt.roundToInt().coerceIn(72, 4320)
                        val pageH = slide.heightPt.roundToInt().coerceIn(72, 4320)
                        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, slide.index1Based).create()
                        val page = pdf.startPage(pageInfo)
                        val canvas = page.canvas
                        val scaleX = pageW / max(1f, slide.widthPt)
                        val scaleY = pageH / max(1f, slide.heightPt)
                        if (scaleX != 1f || scaleY != 1f) {
                            canvas.scale(scaleX, scaleY)
                        }
                        PptxCanvasRenderer.renderSlide(canvas, zip, slide, fontResolver)
                        pdf.finishPage(page)
                    }

                    FileOutputStream(outputFile).use { fos ->
                        pdf.writeTo(fos)
                    }

                    return PptxPdfRenderSummary(
                        outputFile = outputFile,
                        slideCount = presentation.slides.size,
                        slideWidthPt = presentation.slideWidthPt,
                        slideHeightPt = presentation.slideHeightPt,
                        embeddedFontsUsed = fontResolver.embeddedFontsLoadedCount,
                        mappedFonts = fontResolver.fallbackFontsUsed,
                    )
                }
            }
        } finally {
            pdf.close()
        }
    }

    internal fun buildPptxSlideEntryName(
        baseName: String,
        slideIndexZeroBased: Int,
        totalSlides: Int,
        ext: String
    ): String {
        val cleanBase = baseName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.', '_', ' ')
            .ifBlank { "deck" }
        val cleanExt = ext.lowercase().trimStart('.').let { if (it == "jpg" || it == "jpeg") "jpg" else "png" }
        val width = totalSlides.coerceAtLeast(1).toString().length.coerceAtLeast(2)
        val numStr = (slideIndexZeroBased + 1).toString().padStart(width, '0')
        return "${cleanBase}_slide_${numStr}.${cleanExt}"
    }

    private fun renderSlideToBitmap(
        zip: ZipFile,
        slide: PptxOoxmlParser.PptxSlide,
        fontResolver: PptxFontResolver,
        maxSidePx: Float = MAX_RENDER_IMAGE_SIDE_PX
    ): Bitmap {
        val maxSlideDim = max(1f, max(slide.widthPt, slide.heightPt))
        val scale = (maxSidePx / maxSlideDim).coerceIn(0.75f, 3.0f)
        val bmpW = (slide.widthPt * scale).roundToInt().coerceIn(64, 4096)
        val bmpH = (slide.heightPt * scale).roundToInt().coerceIn(64, 4096)

        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        var succeeded = false
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            canvas.save()
            canvas.scale(scale, scale)
            PptxCanvasRenderer.renderSlide(canvas, zip, slide, fontResolver)
            canvas.restore()
            succeeded = true
            return bitmap
        } finally {
            if (!succeeded) {
                bitmap.recycle()
            }
        }
    }

    /**
     * Renders either a chosen single PPTX slide (or 1-slide deck) directly to PNG/JPG, or streams
     * every slide sequentially into a ZIP archive of PNG/JPG images without modifying source `.pptx`.
     */
    fun renderPptxSlidesToImages(
        inputFile: File,
        outputFile: File,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG,
        allSlides: Boolean = true,
        singleSlide1Based: Int = 1,
        quality: Int = 92,
        fontCacheDir: File = outputFile.parentFile ?: inputFile.parentFile ?: File("."),
        onProgress: ((Int, Int) -> Unit)? = null,
    ): PptxImageExportSummary {
        val presentation = PptxOoxmlParser.parse(inputFile)
        if (presentation.slides.isEmpty()) {
            throw IllegalArgumentException("Presentation contains no readable slides")
        }
        val total = presentation.slides.size
        val isJpeg = format == Bitmap.CompressFormat.JPEG
        val ext = if (isJpeg) "jpg" else "png"
        val effectiveQuality = if (isJpeg) quality.coerceIn(50, 100) else 100
        outputFile.parentFile?.mkdirs()

        var success = false
        try {
            ZipFile(inputFile).use { zip ->
                PptxFontResolver(fontCacheDir, zip, presentation.embeddedFonts).use { fontResolver ->
                    if (total == 1 || !allSlides) {
                        val slideIdx = (singleSlide1Based - 1).coerceIn(0, presentation.slides.lastIndex)
                        val slide = presentation.slides[slideIdx]
                        val bitmap = renderSlideToBitmap(zip, slide, fontResolver)
                        try {
                            FileOutputStream(outputFile).use { fos ->
                                if (!bitmap.compress(format, effectiveQuality, fos)) {
                                    throw IllegalStateException("Failed to encode slide image")
                                }
                            }
                        } finally {
                            bitmap.recycle()
                        }
                        success = true
                        return PptxImageExportSummary(
                            outputFile = outputFile,
                            slideCount = total,
                            exportedSlideCount = 1,
                            resolvedSingleSlide = slideIdx + 1,
                            isZipArchive = false,
                            slideWidthPt = presentation.slideWidthPt,
                            slideHeightPt = presentation.slideHeightPt,
                            embeddedFontsUsed = fontResolver.embeddedFontsLoadedCount,
                            mappedFonts = fontResolver.fallbackFontsUsed,
                        )
                    } else {
                        val baseName = inputFile.nameWithoutExtension.ifBlank { "deck" }
                        ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zos ->
                            presentation.slides.forEachIndexed { idx, slide ->
                                onProgress?.invoke(idx + 1, total)
                                val bitmap = renderSlideToBitmap(zip, slide, fontResolver)
                                try {
                                    zos.putNextEntry(ZipEntry(buildPptxSlideEntryName(baseName, idx, total, ext)))
                                    if (!bitmap.compress(format, effectiveQuality, zos)) {
                                        throw IllegalStateException("Failed to encode slide ${idx + 1} image")
                                    }
                                    zos.closeEntry()
                                } finally {
                                    bitmap.recycle()
                                }
                            }
                        }
                        success = true
                        return PptxImageExportSummary(
                            outputFile = outputFile,
                            slideCount = total,
                            exportedSlideCount = total,
                            resolvedSingleSlide = 1,
                            isZipArchive = true,
                            slideWidthPt = presentation.slideWidthPt,
                            slideHeightPt = presentation.slideHeightPt,
                            embeddedFontsUsed = fontResolver.embeddedFontsLoadedCount,
                            mappedFonts = fontResolver.fallbackFontsUsed,
                        )
                    }
                }
            }
        } finally {
            if (!success) {
                outputFile.delete()
            }
        }
    }

    fun renderPptxSlideToImage(
        inputFile: File,
        outputFile: File,
        slideNumber1Based: Int = 1,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG,
        quality: Int = 92,
        fontCacheDir: File = outputFile.parentFile ?: inputFile.parentFile ?: File("."),
    ): PptxPdfRenderSummary {
        val res = renderPptxSlidesToImages(
            inputFile = inputFile,
            outputFile = outputFile,
            format = format,
            allSlides = false,
            singleSlide1Based = slideNumber1Based,
            quality = quality,
            fontCacheDir = fontCacheDir
        )
        return PptxPdfRenderSummary(
            outputFile = res.outputFile,
            slideCount = res.slideCount,
            slideWidthPt = res.slideWidthPt,
            slideHeightPt = res.slideHeightPt,
            embeddedFontsUsed = res.embeddedFontsUsed,
            mappedFonts = res.mappedFonts,
        )
    }

    fun buildPptxHandoutPdf(
        inputFile: File,
        outputFile: File,
        slidesPerPage: Int = 2,
        fontCacheDir: File = outputFile.parentFile ?: inputFile.parentFile ?: File("."),
        onProgress: ((Int, Int) -> Unit)? = null,
    ): PptxPdfRenderSummary {
        val perPage = when (slidesPerPage) {
            3 -> 3
            4 -> 4
            else -> 2
        }
        val presentation = PptxOoxmlParser.parse(inputFile)
        if (presentation.slides.isEmpty()) {
            throw IllegalArgumentException("Presentation contains no readable slides")
        }
        outputFile.parentFile?.mkdirs()

        val isLandscape = perPage == 4
        val sheetW = if (isLandscape) 842 else 595
        val sheetH = if (isLandscape) 595 else 842
        val margin = 36f
        val headerH = 26f
        val footerH = 22f

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(55, 53, 47)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(85, 82, 76)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 208, 202)
            strokeWidth = 0.75f
        }

        val pdf = PdfDocument()
        try {
            ZipFile(inputFile).use { zip ->
                PptxFontResolver(fontCacheDir, zip, presentation.embeddedFonts).use { fontResolver ->
                    val chunks = presentation.slides.chunked(perPage)
                    val totalSheets = chunks.size

                    chunks.forEachIndexed { sheetIdx, chunk ->
                        onProgress?.invoke(sheetIdx + 1, totalSheets)
                        val pageInfo = PdfDocument.PageInfo.Builder(sheetW, sheetH, sheetIdx + 1).create()
                        val page = pdf.startPage(pageInfo)
                        val canvas = page.canvas
                        canvas.drawColor(Color.WHITE)

                        canvas.drawText(
                            "${inputFile.nameWithoutExtension}  •  Handout (${perPage}-up)",
                            margin,
                            margin + 12f,
                            labelPaint,
                        )

                        val bodyTop = margin + headerH
                        val bodyBottom = sheetH - margin - footerH
                        val bodyLeft = margin
                        val bodyRight = sheetW - margin
                        val bodyW = bodyRight - bodyLeft
                        val bodyH = bodyBottom - bodyTop

                        when (perPage) {
                            2 -> {
                                val gap = 22f
                                val slotH = (bodyH - gap) / 2f
                                chunk.forEachIndexed { idx, slide ->
                                    val top = bodyTop + idx * (slotH + gap)
                                    canvas.drawText("Slide ${slide.index1Based}", bodyLeft, top + 10f, labelPaint)
                                    val rect = RectF(bodyLeft, top + 16f, bodyRight, top + slotH)
                                    PptxCanvasRenderer.renderSlideIntoRect(canvas, zip, slide, fontResolver, rect)
                                }
                            }

                            3 -> {
                                val gapY = 18f
                                val slotH = (bodyH - gapY * 2f) / 3f
                                val slideColW = bodyW * 0.50f
                                val notesLeft = bodyLeft + slideColW + 18f
                                val notesRight = bodyRight

                                chunk.forEachIndexed { idx, slide ->
                                    val top = bodyTop + idx * (slotH + gapY)
                                    canvas.drawText("Slide ${slide.index1Based}", bodyLeft, top + 10f, labelPaint)
                                    val slideRect = RectF(bodyLeft, top + 15f, bodyLeft + slideColW, top + slotH)
                                    PptxCanvasRenderer.renderSlideIntoRect(canvas, zip, slide, fontResolver, slideRect)

                                    canvas.drawText("Notes", notesLeft, top + 10f, labelPaint)
                                    val notePreviewLines = wrapTextToWidth(
                                        text = slide.notesText,
                                        paint = notePaint,
                                        maxWidth = notesRight - notesLeft,
                                        maxLines = 4,
                                    )
                                    val lineStep = ((slotH - 18f) / 6f).coerceAtLeast(14f)
                                    for (lineIdx in 1..6) {
                                        val ly = top + 16f + lineIdx * lineStep
                                        if (ly <= top + slotH) {
                                            val preview = notePreviewLines.getOrNull(lineIdx - 1)
                                            if (preview != null) {
                                                canvas.drawText(preview, notesLeft, ly - 3f, notePaint)
                                            }
                                            canvas.drawLine(notesLeft, ly, notesRight, ly, linePaint)
                                        }
                                    }
                                }
                            }

                            else -> {
                                val gapX = 18f
                                val gapY = 18f
                                val cellW = (bodyW - gapX) / 2f
                                val cellH = (bodyH - gapY) / 2f
                                chunk.forEachIndexed { idx, slide ->
                                    val col = idx % 2
                                    val row = idx / 2
                                    val left = bodyLeft + col * (cellW + gapX)
                                    val top = bodyTop + row * (cellH + gapY)
                                    canvas.drawText("Slide ${slide.index1Based}", left, top + 10f, labelPaint)
                                    val rect = RectF(left, top + 15f, left + cellW, top + cellH)
                                    PptxCanvasRenderer.renderSlideIntoRect(canvas, zip, slide, fontResolver, rect)
                                }
                            }
                        }

                        canvas.drawText(
                            "Page ${sheetIdx + 1} of $totalSheets",
                            margin,
                            sheetH - margin + 10f,
                            notePaint,
                        )
                        pdf.finishPage(page)
                    }

                    FileOutputStream(outputFile).use { fos ->
                        pdf.writeTo(fos)
                    }

                    return PptxPdfRenderSummary(
                        outputFile = outputFile,
                        slideCount = presentation.slides.size,
                        slideWidthPt = presentation.slideWidthPt,
                        slideHeightPt = presentation.slideHeightPt,
                        embeddedFontsUsed = fontResolver.embeddedFontsLoadedCount,
                        mappedFonts = fontResolver.fallbackFontsUsed,
                    )
                }
            }
        } finally {
            pdf.close()
        }
    }

    fun convertPptxToMarkdown(
        inputFile: File,
        outputFile: File,
    ): PptxTextExtractSummary {
        val presentation = PptxOoxmlParser.parse(inputFile)
        if (presentation.slides.isEmpty()) {
            throw IllegalArgumentException("Presentation contains no readable slides")
        }
        outputFile.parentFile?.mkdirs()

        val sb = StringBuilder()
        sb.append("# ").append(MediaEngine.escapeMarkdownText(inputFile.nameWithoutExtension))
            .append(" (").append(presentation.slides.size).append(" slides)\n\n")

        var tableCount = 0
        var noteCount = 0

        for (slide in presentation.slides) {
            val heading = slide.extractHeading()
            sb.append("## Slide ").append(slide.index1Based)
            if (!heading.isNullOrBlank()) {
                sb.append(": ").append(MediaEngine.escapeMarkdownText(heading))
            }
            if (slide.hidden) {
                sb.append(" _(Hidden)_")
            }
            sb.append("\n\n")

            var headingSkipped = false
            for (element in slide.elements) {
                when (element) {
                    is PptxOoxmlParser.PptxElement.Shape -> {
                        val body = element.textBody ?: continue
                        for (para in body.paragraphs) {
                            val rawLine = para.runs.joinToString("") { it.text }.trim()
                            if (rawLine.isEmpty()) continue
                            if (!headingSkipped && heading != null && rawLine == heading) {
                                headingSkipped = true
                                continue
                            }
                            val formattedRuns = formatMarkdownRuns(para.runs)
                            if (para.bulletPrefix != null) {
                                val indent = "  ".repeat(para.level.coerceIn(0, 4))
                                sb.append(indent).append("- ").append(formattedRuns).append('\n')
                            } else {
                                sb.append(formattedRuns).append("\n\n")
                            }
                        }
                        if (body.paragraphs.any { it.bulletPrefix != null }) {
                            sb.append('\n')
                        }
                    }

                    is PptxOoxmlParser.PptxElement.Table -> {
                        tableCount++
                        appendMarkdownTable(sb, element)
                    }

                    is PptxOoxmlParser.PptxElement.Picture -> {
                        val assetName = element.imageEntryPath.substringAfterLast('/')
                        sb.append("_[Embedded image: ")
                            .append(MediaEngine.escapeMarkdownText(assetName))
                            .append("]_\n\n")
                    }
                }
            }

            if (slide.notesText.isNotBlank()) {
                noteCount++
                sb.append("> **Speaker Notes:** ")
                    .append(MediaEngine.escapeMarkdownText(slide.notesText.replace('\n', ' ')))
                    .append("\n\n")
            }
        }

        val content = sb.toString().trimEnd() + "\n"
        outputFile.writeText(content, StandardCharsets.UTF_8)
        return PptxTextExtractSummary(
            outputFile = outputFile,
            slideCount = presentation.slides.size,
            tableCount = tableCount,
            noteCount = noteCount,
            characterCount = content.length,
        )
    }

    fun convertPptxToHtml(
        inputFile: File,
        outputFile: File,
        fontCacheDir: File = outputFile.parentFile ?: inputFile.parentFile ?: File("."),
        onProgress: ((Int, Int) -> Unit)? = null,
    ): PptxTextExtractSummary {
        val presentation = PptxOoxmlParser.parse(inputFile)
        if (presentation.slides.isEmpty()) {
            throw IllegalArgumentException("Presentation contains no readable slides")
        }
        outputFile.parentFile?.mkdirs()

        var tableCount = 0
        var noteCount = 0
        val total = presentation.slides.size
        val safeTitle = DocumentEngine.escapeXml(inputFile.nameWithoutExtension)
        val safeName = DocumentEngine.escapeXml(inputFile.name)

        val html = buildString {
            append("""
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>$safeTitle — MELD Slide Reader</title>
                  <style>
                    body { margin: 0; padding: 24px; background: #0D0E12; color: #F5F7FA; font-family: system-ui, -apple-system, sans-serif; line-height: 1.55; }
                    .header, .slide { max-width: 860px; margin: 0 auto 20px; background: #151821; border: 1px solid #2B3042; border-radius: 14px; padding: 20px; }
                    .tag { display: inline-block; background: #FF6A2B; color: #fff; padding: 4px 10px; border-radius: 6px; font-size: 11px; font-weight: bold; }
                    .badge { color: #FFB347; font-family: monospace; font-size: 12px; }
                    .slide-img { width: 100%; height: auto; border-radius: 10px; margin: 12px 0; border: 1px solid #2B3042; display: block; background: #fff; }
                    table { width: 100%; border-collapse: collapse; margin: 12px 0; font-size: 14px; }
                    th, td { border: 1px solid #2B3042; padding: 8px 10px; text-align: left; }
                    th { background: #1E2230; }
                    details { margin-top: 12px; background: #1E2230; border-radius: 8px; padding: 10px 12px; border: 1px solid #2B3042; }
                    summary { cursor: pointer; font-weight: 600; color: #FFB347; }
                    .meta { color: #9BA3B5; font-size: 13px; }
                  </style>
                </head>
                <body>
                  <div class="header">
                    <span class="tag">MELD PPTX READER</span>
                    <h2>$safeName</h2>
                    <p class="meta">Slides: $total • Canvas: ${presentation.slideWidthPt.roundToInt()}×${presentation.slideHeightPt.roundToInt()} pt • Offline Local Reader</p>
                  </div>
            """.trimIndent())

            ZipFile(inputFile).use { zip ->
                PptxFontResolver(fontCacheDir, zip, presentation.embeddedFonts).use { fontResolver ->
                    presentation.slides.forEachIndexed { idx, slide ->
                        onProgress?.invoke(idx + 1, total)
                        val heading = slide.extractHeading()
                        append("<section class=\"slide\"><span class=\"badge\">SLIDE ${slide.index1Based} OF $total</span>")
                        if (!heading.isNullOrBlank()) {
                            append("<h3>").append(DocumentEngine.escapeXml(heading)).append("</h3>")
                        }
                        if (slide.hidden) {
                            append("<p class=\"meta\"><em>Hidden slide</em></p>")
                        }
                        if (idx < MAX_HTML_SLIDE_IMAGES) {
                            val bmp = renderSlideToBitmap(zip, slide, fontResolver, maxSidePx = 960f)
                            val b64 = try {
                                val baos = ByteArrayOutputStream()
                                if (bmp.compress(Bitmap.CompressFormat.JPEG, 84, baos)) {
                                    Base64.getEncoder().encodeToString(baos.toByteArray())
                                } else null
                            } finally {
                                bmp.recycle()
                            }
                            if (b64 != null) {
                                append("<img class=\"slide-img\" alt=\"Slide ${slide.index1Based}\" src=\"data:image/jpeg;base64,$b64\"/>")
                            }
                        }

                        for (element in slide.elements) {
                            when (element) {
                                is PptxOoxmlParser.PptxElement.Shape -> {
                                    val body = element.textBody ?: continue
                                    val bulletParas = mutableListOf<String>()
                                    for (para in body.paragraphs) {
                                        val line = para.runs.joinToString("") { it.text }.trim()
                                        if (line.isEmpty()) continue
                                        if (para.bulletPrefix != null) {
                                            bulletParas += line
                                        } else {
                                            if (bulletParas.isNotEmpty()) {
                                                append("<ul>")
                                                bulletParas.forEach { append("<li>${DocumentEngine.escapeXml(it)}</li>") }
                                                append("</ul>")
                                                bulletParas.clear()
                                            }
                                            append("<p>").append(DocumentEngine.escapeXml(line)).append("</p>")
                                        }
                                    }
                                    if (bulletParas.isNotEmpty()) {
                                        append("<ul>")
                                        bulletParas.forEach { append("<li>${DocumentEngine.escapeXml(it)}</li>") }
                                        append("</ul>")
                                    }
                                }

                                is PptxOoxmlParser.PptxElement.Table -> {
                                    tableCount++
                                    append("<table>")
                                    element.rows.forEachIndexed { rIdx, row ->
                                        val tag = if (rIdx == 0) "th" else "td"
                                        append("<tr>")
                                        row.cells.filterNot { it.mergedAway }.forEach { cell ->
                                            val text = cell.textBody?.paragraphs
                                                ?.joinToString(" ") { p -> p.runs.joinToString("") { it.text }.trim() }
                                                ?.trim()
                                                .orEmpty()
                                            append("<$tag>${DocumentEngine.escapeXml(text)}</$tag>")
                                        }
                                        append("</tr>")
                                    }
                                    append("</table>")
                                }

                                is PptxOoxmlParser.PptxElement.Picture -> Unit
                            }
                        }

                        if (slide.notesText.isNotBlank()) {
                            noteCount++
                            append("<details><summary>Speaker Notes</summary><p>")
                                .append(DocumentEngine.escapeXml(slide.notesText.trim()))
                                .append("</p></details>")
                        }
                        append("</section>")
                    }
                }
            }
            append("</body></html>")
        }

        outputFile.writeText(html, StandardCharsets.UTF_8)
        return PptxTextExtractSummary(
            outputFile = outputFile,
            slideCount = total,
            tableCount = tableCount,
            noteCount = noteCount,
            characterCount = html.length,
        )
    }

    fun convertPptxToDocx(
        inputFile: File,
        outputFile: File,
        onProgress: ((Int, Int) -> Unit)? = null,
    ): PptxTextExtractSummary {
        val presentation = PptxOoxmlParser.parse(inputFile)
        if (presentation.slides.isEmpty()) {
            throw IllegalArgumentException("Presentation contains no readable slides")
        }
        outputFile.parentFile?.mkdirs()

        var tableCount = 0
        var noteCount = 0
        val total = presentation.slides.size

        val docXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""")
            append("<w:body>")
            append("<w:p><w:pPr><w:pStyle w:val=\"Title\"/></w:pPr><w:r><w:t>${DocumentEngine.escapeXml(inputFile.nameWithoutExtension)}</w:t></w:r></w:p>")
            append("<w:p><w:r><w:t>Converted locally by MELD for Android • Slides: $total</w:t></w:r></w:p>")

            presentation.slides.forEachIndexed { idx, slide ->
                onProgress?.invoke(idx + 1, total)
                val heading = slide.extractHeading()
                val titleText = buildString {
                    append("Slide ${slide.index1Based}")
                    if (!heading.isNullOrBlank()) append(": $heading")
                    if (slide.hidden) append(" [Hidden]")
                }
                append("<w:p><w:pPr><w:pStyle w:val=\"Heading1\"/></w:pPr><w:r><w:t xml:space=\"preserve\">${DocumentEngine.escapeXml(titleText)}</w:t></w:r></w:p>")

                var headingSkipped = false
                for (element in slide.elements) {
                    when (element) {
                        is PptxOoxmlParser.PptxElement.Shape -> {
                            val body = element.textBody ?: continue
                            for (para in body.paragraphs) {
                                val rawLine = para.runs.joinToString("") { it.text }.trim()
                                if (rawLine.isEmpty()) continue
                                if (!headingSkipped && heading != null && rawLine == heading) {
                                    headingSkipped = true
                                    continue
                                }
                                val line = if (para.bulletPrefix != null) {
                                    val indent = "  ".repeat(para.level.coerceIn(0, 4))
                                    "$indent• $rawLine"
                                } else {
                                    rawLine
                                }
                                append("<w:p><w:r><w:t xml:space=\"preserve\">${DocumentEngine.escapeXml(line)}</w:t></w:r></w:p>")
                            }
                        }

                        is PptxOoxmlParser.PptxElement.Table -> {
                            tableCount++
                            append("<w:tbl>")
                            for (row in element.rows) {
                                val cells = row.cells.filterNot { it.mergedAway }
                                if (cells.isEmpty()) continue
                                append("<w:tr>")
                                for (cell in cells) {
                                    val cellText = cell.textBody?.paragraphs
                                        ?.joinToString(" ") { p -> p.runs.joinToString("") { it.text }.trim() }
                                        ?.trim()
                                        .orEmpty()
                                    append("<w:tc><w:p><w:r><w:t xml:space=\"preserve\">${DocumentEngine.escapeXml(cellText)}</w:t></w:r></w:p></w:tc>")
                                }
                                append("</w:tr>")
                            }
                            append("</w:tbl>")
                        }

                        is PptxOoxmlParser.PptxElement.Picture -> Unit
                    }
                }

                if (slide.notesText.isNotBlank()) {
                    noteCount++
                    append("<w:p><w:r><w:t xml:space=\"preserve\">Speaker Notes: ${DocumentEngine.escapeXml(slide.notesText.trim())}</w:t></w:r></w:p>")
                }
            }

            append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/></w:sectPr>")
            append("</w:body></w:document>")
        }

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
            </Types>""".trimIndent()

        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>""".trimIndent()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zos ->
            zos.putNextEntry(ZipEntry("[Content_Types].xml"))
            zos.write(contentTypes.toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("_rels/.rels"))
            zos.write(rels.toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("word/document.xml"))
            zos.write(docXml.toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()
        }

        return PptxTextExtractSummary(
            outputFile = outputFile,
            slideCount = total,
            tableCount = tableCount,
            noteCount = noteCount,
            characterCount = docXml.length,
        )
    }

    fun extractPptxPlainText(
        inputFile: File,
        outputFile: File,
    ): PptxTextExtractSummary {
        val presentation = PptxOoxmlParser.parse(inputFile)
        if (presentation.slides.isEmpty()) {
            throw IllegalArgumentException("Presentation contains no readable slides")
        }
        outputFile.parentFile?.mkdirs()

        val sb = StringBuilder()
        var tableCount = 0
        var noteCount = 0

        for (slide in presentation.slides) {
            sb.append("=== Slide ").append(slide.index1Based)
            if (slide.hidden) sb.append(" [Hidden]")
            sb.append(" ===\n")

            for (element in slide.elements) {
                when (element) {
                    is PptxOoxmlParser.PptxElement.Shape -> {
                        val body = element.textBody ?: continue
                        for (para in body.paragraphs) {
                            val rawLine = para.runs.joinToString("") { it.text }.trim()
                            if (rawLine.isEmpty()) continue
                            val indent = "  ".repeat(para.level.coerceIn(0, 4))
                            if (para.bulletPrefix != null) {
                                sb.append(indent).append(para.bulletPrefix).append(' ').append(rawLine).append('\n')
                            } else {
                                sb.append(rawLine).append('\n')
                            }
                        }
                    }

                    is PptxOoxmlParser.PptxElement.Table -> {
                        tableCount++
                        for (row in element.rows) {
                            val rowCells = row.cells.filterNot { it.mergedAway }.map { cell ->
                                cell.textBody?.paragraphs
                                    ?.joinToString(" ") { p -> p.runs.joinToString("") { it.text }.trim() }
                                    ?.trim()
                                    .orEmpty()
                            }
                            sb.append(rowCells.joinToString("\t")).append('\n')
                        }
                    }

                    is PptxOoxmlParser.PptxElement.Picture -> Unit
                }
            }

            if (slide.notesText.isNotBlank()) {
                noteCount++
                sb.append("\n[Speaker Notes]\n").append(slide.notesText.trim()).append('\n')
            }
            sb.append('\n')
        }

        val content = sb.toString().trimEnd() + "\n"
        outputFile.writeText(content, StandardCharsets.UTF_8)
        return PptxTextExtractSummary(
            outputFile = outputFile,
            slideCount = presentation.slides.size,
            tableCount = tableCount,
            noteCount = noteCount,
            characterCount = content.length,
        )
    }

    /**
     * Produces a privacy-cleaned `.pptx` copy:
     * - Strips `docProps/core.xml` author/creator/timestamps/revisions & `docProps/app.xml` Company/Manager.
     * - Drops `docProps/custom.xml`, speaker notes (`ppt/notesSlides/...`), and comments (`ppt/comments/...`,
     *   `ppt/commentAuthors.xml`) plus removes their relationships from `*.rels` and `[Content_Types].xml`.
     * - Copies every slide XML, layout, master, theme, embedded font, and media entry byte-for-byte untouched.
     */
    fun sanitizePptx(
        inputFile: File,
        outputFile: File,
        stripNotes: Boolean = true,
        stripComments: Boolean = true,
    ): PptxSanitizeSummary {
        val slideCount = countSlides(inputFile)
            ?: throw IllegalArgumentException("File is not a valid OOXML .pptx archive")
        outputFile.parentFile?.mkdirs()

        var preservedEntries = 0
        var strippedNotesCount = 0
        var strippedCommentsCount = 0
        var cleanedMetadataFiles = 0
        val removedPartPaths = HashSet<String>()

        ZipFile(inputFile).use { zip ->
            val entries = zip.entries().toList()
            for (entry in entries) {
                val name = entry.name.trimStart('/')
                if (name.contains("..")) continue
                if (shouldStripEntry(name, stripNotes, stripComments)) {
                    removedPartPaths.add("/$name")
                }
            }

            ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zos ->
                for (entry in entries) {
                    if (entry.isDirectory) continue
                    val name = entry.name.trimStart('/')
                    if (name.isEmpty() || name.contains("..")) continue

                    when {
                        shouldStripEntry(name, stripNotes, stripComments) -> {
                            when {
                                isNotesPart(name) && !name.endsWith(".rels") -> strippedNotesCount++
                                isCommentsPart(name) && !name.endsWith(".rels") -> strippedCommentsCount++
                            }
                        }

                        name.equals("docProps/core.xml", ignoreCase = true) -> {
                            cleanedMetadataFiles++
                            val raw = readEntryBytesCapped(zip, entry)
                            val scrubbed = scrubCorePropertiesXml(raw)
                            writeZipEntryBytes(zos, name, scrubbed)
                        }

                        name.equals("docProps/app.xml", ignoreCase = true) -> {
                            cleanedMetadataFiles++
                            val raw = readEntryBytesCapped(zip, entry)
                            val scrubbed = scrubAppPropertiesXml(raw)
                            writeZipEntryBytes(zos, name, scrubbed)
                        }

                        name.equals("[Content_Types].xml", ignoreCase = true) -> {
                            val raw = readEntryBytesCapped(zip, entry)
                            val cleaned = cleanContentTypesXml(raw, removedPartPaths)
                            writeZipEntryBytes(zos, name, cleaned)
                        }

                        name.endsWith(".rels", ignoreCase = true) -> {
                            val raw = readEntryBytesCapped(zip, entry)
                            val cleaned = cleanRelsXml(raw, name, stripNotes, stripComments)
                            writeZipEntryBytes(zos, name, cleaned)
                        }

                        else -> {
                            // Byte-for-byte preservation of slide*.xml, slideLayouts, slideMasters, theme, fonts, media
                            preservedEntries++
                            zos.putNextEntry(ZipEntry(name))
                            zip.getInputStream(entry).use { input ->
                                input.copyTo(zos)
                            }
                            zos.closeEntry()
                        }
                    }
                }
            }
        }

        return PptxSanitizeSummary(
            outputFile = outputFile,
            slideCount = slideCount,
            preservedEntries = preservedEntries,
            strippedNotesCount = strippedNotesCount,
            strippedCommentsCount = strippedCommentsCount,
            cleanedMetadataFiles = cleanedMetadataFiles,
        )
    }

    private fun shouldStripEntry(name: String, stripNotes: Boolean, stripComments: Boolean): Boolean {
        if (name.equals("docProps/custom.xml", ignoreCase = true)) return true
        if (stripNotes && isNotesPart(name)) return true
        if (stripComments && isCommentsPart(name)) return true
        return false
    }

    private fun isNotesPart(name: String): Boolean {
        val lower = name.lowercase(Locale.US)
        return lower.startsWith("ppt/notesslides/")
    }

    private fun isCommentsPart(name: String): Boolean {
        val lower = name.lowercase(Locale.US)
        return lower.startsWith("ppt/comments/") ||
            lower.startsWith("ppt/authors/") ||
            lower == "ppt/commentauthors.xml"
    }

    private fun readEntryBytesCapped(zip: ZipFile, entry: ZipEntry): ByteArray {
        val maxXmlBytes = 16 * 1024 * 1024
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        zip.getInputStream(entry).use { input ->
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                total += n
                if (total > maxXmlBytes) {
                    throw IllegalArgumentException("XML entry exceeds safety limit: ${entry.name}")
                }
                baos.write(buf, 0, n)
            }
        }
        return baos.toByteArray()
    }

    private fun writeZipEntryBytes(zos: ZipOutputStream, name: String, bytes: ByteArray) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(bytes)
        zos.closeEntry()
    }

    private fun scrubCorePropertiesXml(rawBytes: ByteArray): ByteArray {
        val doc = runCatching { PptxOoxmlParser.parseXmlSafe(rawBytes) }.getOrElse { return rawBytes }
        val root = doc.documentElement ?: return rawBytes
        val piiTags = setOf("creator", "lastModifiedBy", "created", "modified", "lastPrinted")
        val children = root.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i) as? Element ?: continue
            val local = child.localName ?: child.tagName.substringAfter(':')
            when (local) {
                in piiTags -> child.textContent = ""
                "revision" -> child.textContent = "1"
            }
        }
        return serializeXml(doc)
    }

    private fun scrubAppPropertiesXml(rawBytes: ByteArray): ByteArray {
        val doc = runCatching { PptxOoxmlParser.parseXmlSafe(rawBytes) }.getOrElse { return rawBytes }
        val root = doc.documentElement ?: return rawBytes
        val stripTags = setOf("Company", "Manager", "Template")
        val children = root.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i) as? Element ?: continue
            val local = child.localName ?: child.tagName.substringAfter(':')
            if (local in stripTags) {
                child.textContent = ""
            }
        }
        return serializeXml(doc)
    }

    private fun cleanContentTypesXml(rawBytes: ByteArray, removedPartPaths: Set<String>): ByteArray {
        if (removedPartPaths.isEmpty()) return rawBytes
        val doc = runCatching { PptxOoxmlParser.parseXmlSafe(rawBytes) }.getOrElse { return rawBytes }
        val root = doc.documentElement ?: return rawBytes
        val toRemove = ArrayList<Element>()
        val children = root.childNodes
        for (i in 0 until children.length) {
            val el = children.item(i) as? Element ?: continue
            val local = el.localName ?: el.tagName.substringAfter(':')
            if (local == "Override") {
                val partName = el.getAttribute("PartName")
                if (removedPartPaths.any { it.equals(partName, ignoreCase = true) }) {
                    toRemove.add(el)
                }
            }
        }
        for (el in toRemove) {
            root.removeChild(el)
        }
        return serializeXml(doc)
    }

    private fun cleanRelsXml(
        rawBytes: ByteArray,
        relsEntryName: String,
        stripNotes: Boolean,
        stripComments: Boolean,
    ): ByteArray {
        val doc = runCatching { PptxOoxmlParser.parseXmlSafe(rawBytes) }.getOrElse { return rawBytes }
        val root = doc.documentElement ?: return rawBytes
        val baseDir = relsEntryName.substringBeforeLast("/_rels/", "")
        val toRemove = ArrayList<Element>()
        val children = root.childNodes
        for (i in 0 until children.length) {
            val el = children.item(i) as? Element ?: continue
            val local = el.localName ?: el.tagName.substringAfter(':')
            if (local != "Relationship") continue
            val type = el.getAttribute("Type").lowercase(Locale.US)
            val target = el.getAttribute("Target")
            val resolved = PptxOoxmlParser.normalizeOpcTarget(baseDir, target)?.lowercase(Locale.US).orEmpty()

            val shouldDrop = resolved == "docprops/custom.xml" ||
                type.endsWith("/custom-properties") ||
                (stripNotes && (type.endsWith("/notesslide") || resolved.startsWith("ppt/notesslides/"))) ||
                (stripComments && (
                    type.endsWith("/comments") ||
                        type.endsWith("/commentauthors") ||
                        resolved.startsWith("ppt/comments/") ||
                        resolved.startsWith("ppt/authors/") ||
                        resolved == "ppt/commentauthors.xml"
                    ))
            if (shouldDrop) {
                toRemove.add(el)
            }
        }
        for (el in toRemove) {
            root.removeChild(el)
        }
        return serializeXml(doc)
    }

    private fun serializeXml(doc: Document): ByteArray {
        val tf = TransformerFactory.newInstance()
        runCatching { tf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
        val transformer = tf.newTransformer().apply {
            setOutputProperty(OutputKeys.ENCODING, "UTF-8")
            setOutputProperty(OutputKeys.METHOD, "xml")
            setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no")
        }
        val out = ByteArrayOutputStream()
        transformer.transform(DOMSource(doc), StreamResult(out))
        return out.toByteArray()
    }

    private fun formatMarkdownRuns(runs: List<PptxOoxmlParser.PptxTextRun>): String {
        val sb = StringBuilder()
        for (run in runs) {
            val raw = run.text.replace('\u000B', ' ')
            if (raw.isEmpty()) continue
            val escaped = MediaEngine.escapeMarkdownText(raw)
            val trimmed = escaped.trim()
            if (trimmed.isEmpty()) {
                sb.append(escaped)
                continue
            }
            val leading = escaped.takeWhile { it.isWhitespace() }
            val trailing = escaped.reversed().takeWhile { it.isWhitespace() }.reversed()
            var core = trimmed
            if (run.strikethrough) core = "~~$core~~"
            if (run.bold && run.italic) {
                core = "***$core***"
            } else if (run.bold) {
                core = "**$core**"
            } else if (run.italic) {
                core = "*$core*"
            }
            sb.append(leading).append(core).append(trailing)
        }
        return sb.toString().trim()
    }

    private fun appendMarkdownTable(sb: StringBuilder, table: PptxOoxmlParser.PptxElement.Table) {
        if (table.rows.isEmpty()) return
        val visibleRows = table.rows.map { row ->
            row.cells.filterNot { it.mergedAway }.map { cell ->
                val raw = cell.textBody?.paragraphs
                    ?.joinToString(" ") { p -> p.runs.joinToString("") { it.text }.trim() }
                    ?.trim()
                    .orEmpty()
                MediaEngine.escapeMarkdownCell(raw).ifBlank { " " }
            }
        }.filter { it.isNotEmpty() }
        if (visibleRows.isEmpty()) return

        val colCount = max(1, visibleRows.maxOf { it.size })
        val header = List(colCount) { idx -> visibleRows.first().getOrNull(idx) ?: " " }
        sb.append("| ").append(header.joinToString(" | ")).append(" |\n")
        sb.append("| ").append(List(colCount) { "---" }.joinToString(" | ")).append(" |\n")
        for (row in visibleRows.drop(1)) {
            val padded = List(colCount) { idx -> row.getOrNull(idx) ?: " " }
            sb.append("| ").append(padded.joinToString(" | ")).append(" |\n")
        }
        sb.append('\n')
    }

    private fun wrapTextToWidth(
        text: String,
        paint: Paint,
        maxWidth: Float,
        maxLines: Int,
    ): List<String> {
        if (text.isBlank() || maxWidth <= 20f || maxLines <= 0) return emptyList()
        val words = text.trim().split(Regex("\\s+"))
        val lines = ArrayList<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                if (current.isNotEmpty()) current.append(' ')
                current.append(word)
            } else {
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                    if (lines.size >= maxLines) return lines
                }
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(current.toString())
        }
        return lines
    }

    /**
     * Reads author/company metadata and speaker note count from a `.pptx` package.
     */
    fun inspectPptxMetadata(inputFile: File): List<Pair<String, String>> {
        if (!inputFile.isFile) return emptyList()
        return runCatching {
            val tags = mutableListOf<Pair<String, String>>()
            java.util.zip.ZipFile(inputFile).use { zip ->
                val core = zip.getEntry("docProps/core.xml")?.let {
                    zip.getInputStream(it).bufferedReader().use { r -> r.readText() }
                }.orEmpty()
                Regex("<dc:creator>([^<]{1,120})</dc:creator>").find(core)?.groupValues?.getOrNull(1)?.trim()
                    ?.takeIf { it.isNotEmpty() }?.let { tags.add("Author" to it) }
                Regex("<cp:lastModifiedBy>([^<]{1,120})</cp:lastModifiedBy>").find(core)?.groupValues?.getOrNull(1)?.trim()
                    ?.takeIf { it.isNotEmpty() }?.let { tags.add("Last modified by" to it) }

                val app = zip.getEntry("docProps/app.xml")?.let {
                    zip.getInputStream(it).bufferedReader().use { r -> r.readText() }
                }.orEmpty()
                Regex("<Company>([^<]{1,120})</Company>").find(app)?.groupValues?.getOrNull(1)?.trim()
                    ?.takeIf { it.isNotEmpty() }?.let { tags.add("Company" to it) }
                Regex("<Manager>([^<]{1,120})</Manager>").find(app)?.groupValues?.getOrNull(1)?.trim()
                    ?.takeIf { it.isNotEmpty() }?.let { tags.add("Manager" to it) }

                val notesCount = zip.entries().asSequence().count {
                    it.name.startsWith("ppt/notesSlides/notesSlide") && it.name.endsWith(".xml")
                }
                if (notesCount > 0) {
                    tags.add("Speaker notes" to "$notesCount note slide(s)")
                }
            }
            tags
        }.getOrDefault(emptyList())
    }
}
