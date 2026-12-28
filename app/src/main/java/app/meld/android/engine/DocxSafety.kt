package app.meld.android.engine

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

/** Reads .docx parts with limits, so a tiny file cannot expand until the app runs out of memory. */
internal class DocxReader(
    private val zip: ZipFile,
    private val maxEntryBytes: Int = 20 * 1024 * 1024,
    private val maxTotalBytes: Long = 80L * 1024 * 1024
) {
    private val counted = mutableSetOf<String>()
    private var total = 0L

    fun bytes(path: String): ByteArray? {
        val entry = zip.getEntry(path) ?: return null
        val data = zip.getInputStream(entry).use { readBounded(it) }
        if (counted.add(path)) {
            total += data.size
            require(total <= maxTotalBytes) { "This Word file is too large to convert" }
        }
        return data
    }

    // Counts real bytes: the size written in a ZIP header cannot be trusted
    private fun readBounded(stream: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) return out.toByteArray()
            require(out.size() + read <= maxEntryBytes) { "A part of this Word file is too large" }
            out.write(buffer, 0, read)
        }
    }

    fun xml(path: String): Element? = bytes(path)?.let { parseDocxXml(it) }
}

/** Parses XML after rejecting DOCTYPE and ENTITY declarations, which real Word files never use. */
internal fun parseDocxXml(data: ByteArray): Element {
    // Dropping zero bytes also catches UTF-16 encoded declarations
    val text = String(data.filter { it != 0.toByte() }.toByteArray(), Charsets.ISO_8859_1)
    require(!text.contains("<!DOCTYPE", true) && !text.contains("<!ENTITY", true)) {
        "Unsafe XML in Word file"
    }
    return DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(ByteArrayInputStream(data)).documentElement
}
