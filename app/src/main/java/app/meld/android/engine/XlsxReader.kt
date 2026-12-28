package app.meld.android.engine

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipFile
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.min

/**
 * Pure-Kotlin OOXML `.xlsx` reader using safe JDK XML parsing (XXE disabled)
 * with zero external dependencies so it runs identically on Android and JVM host tests.
 */
object XlsxReader {

    private const val MAX_XML_ENTRY_BYTES = 20L * 1024L * 1024L

    fun parseRows(
        inputFile: File,
        maxRows: Int = 5000,
        maxCols: Int = 100
    ): List<List<String>> {
        require(inputFile.isFile) { "Spreadsheet not found: ${inputFile.name}" }
        ZipFile(inputFile).use { zip ->
            val sharedStrings = readSharedStrings(zip)
            val sheetPath = resolveFirstSheetPath(zip)
            val sheetBytes = readBoundedEntry(zip, sheetPath)
                ?: throw IllegalArgumentException("Worksheet not found in ${inputFile.name}")
            return parseWorksheetXml(sheetBytes, sharedStrings, maxRows, maxCols)
        }
    }

    internal fun columnLettersToIndex(cellRef: String): Int {
        var col = 0
        var seenLetter = false
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                seenLetter = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                seenLetter = true
            } else {
                break
            }
        }
        return if (seenLetter) (col - 1).coerceAtLeast(0) else -1
    }

    private fun readSharedStrings(zip: ZipFile): List<String> {
        val bytes = readBoundedEntry(zip, "xl/sharedStrings.xml") ?: return emptyList()
        val doc = parseXmlSafe(bytes)
        val siNodes = doc.getElementsByTagNameNS("*", "si")
        val out = ArrayList<String>(siNodes.length)
        for (i in 0 until siNodes.length) {
            val si = siNodes.item(i) as? Element ?: continue
            val tNodes = si.getElementsByTagNameNS("*", "t")
            val sb = StringBuilder()
            for (j in 0 until tNodes.length) {
                sb.append(tNodes.item(j).textContent ?: "")
            }
            out.add(sb.toString())
        }
        return out
    }

    private fun resolveFirstSheetPath(zip: ZipFile): String {
        val fallback = zip.entries().asSequence()
            .map { it.name }
            .filter { it.startsWith("xl/worksheets/") && it.endsWith(".xml") }
            .sorted()
            .firstOrNull() ?: "xl/worksheets/sheet1.xml"

        val wbBytes = readBoundedEntry(zip, "xl/workbook.xml") ?: return fallback
        val relsBytes = readBoundedEntry(zip, "xl/_rels/workbook.xml.rels") ?: return fallback

        return runCatching {
            val wbDoc = parseXmlSafe(wbBytes)
            val sheets = wbDoc.getElementsByTagNameNS("*", "sheet")
            if (sheets.length == 0) return fallback
            val firstSheet = sheets.item(0) as? Element ?: return fallback
            val relId = firstSheet.getAttributeNS(
                "http://schemas.openxmlformats.org/officeDocument/2006/relationships",
                "id"
            ).ifBlank { firstSheet.getAttribute("r:id") }
            if (relId.isBlank()) return fallback

            val relsDoc = parseXmlSafe(relsBytes)
            val rels = relsDoc.getElementsByTagNameNS("*", "Relationship")
            for (i in 0 until rels.length) {
                val rel = rels.item(i) as? Element ?: continue
                if (rel.getAttribute("Id") == relId) {
                    val target = rel.getAttribute("Target").trim()
                    val normalized = when {
                        target.startsWith("/") -> target.trimStart('/')
                        target.startsWith("xl/") -> target
                        else -> "xl/${target.trimStart('/')}"
                    }
                    if (zip.getEntry(normalized) != null) return normalized
                }
            }
            fallback
        }.getOrDefault(fallback)
    }

    private fun parseWorksheetXml(
        xmlBytes: ByteArray,
        sharedStrings: List<String>,
        maxRows: Int,
        maxCols: Int
    ): List<List<String>> {
        val doc = parseXmlSafe(xmlBytes)
        val rowNodes = doc.getElementsByTagNameNS("*", "row")
        val rows = ArrayList<List<String>>(min(rowNodes.length, maxRows))

        for (r in 0 until rowNodes.length) {
            if (rows.size >= maxRows) break
            val rowEl = rowNodes.item(r) as? Element ?: continue
            val cells = rowEl.getElementsByTagNameNS("*", "c")
            if (cells.length == 0) continue

            val values = mutableListOf<String>()
            var nextFallbackIdx = 0

            for (c in 0 until cells.length) {
                val cellEl = cells.item(c) as? Element ?: continue
                val ref = cellEl.getAttribute("r")
                val colIdx = columnLettersToIndex(ref).let { if (it >= 0) it else nextFallbackIdx }
                if (colIdx >= maxCols) continue
                while (values.size <= colIdx) {
                    values.add("")
                }

                val cellType = cellEl.getAttribute("t")
                val rawValue = when (cellType) {
                    "s" -> {
                        val idx = firstDirectChildText(cellEl, "v")?.trim()?.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                    }
                    "inlineStr" -> {
                        val tNodes = cellEl.getElementsByTagNameNS("*", "t")
                        buildString {
                            for (t in 0 until tNodes.length) {
                                append(tNodes.item(t).textContent ?: "")
                            }
                        }
                    }
                    "b" -> {
                        when (firstDirectChildText(cellEl, "v")?.trim()) {
                            "1" -> "TRUE"
                            "0" -> "FALSE"
                            else -> ""
                        }
                    }
                    else -> firstDirectChildText(cellEl, "v")?.trim() ?: ""
                }

                values[colIdx] = rawValue.trim()
                nextFallbackIdx = colIdx + 1
            }

            if (values.any { it.isNotEmpty() }) {
                rows.add(values)
            }
        }
        return rows
    }

    private fun firstDirectChildText(parent: Element, localName: String): String? {
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            if (child.nodeType == Node.ELEMENT_NODE) {
                val name = child.localName ?: child.nodeName.substringAfter(':')
                if (name == localName) return child.textContent
            }
        }
        return null
    }

    private fun readBoundedEntry(zip: ZipFile, path: String): ByteArray? {
        val entry = zip.getEntry(path) ?: return null
        zip.getInputStream(entry).use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                total += n
                require(total <= MAX_XML_ENTRY_BYTES) {
                    "Spreadsheet XML entry exceeds 20 MB safety limit."
                }
                out.write(buf, 0, n)
            }
            return out.toByteArray()
        }
    }

    private fun parseXmlSafe(bytes: ByteArray) = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = true
        runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
        runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        isXIncludeAware = false
        isExpandEntityReferences = false
    }.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
}
