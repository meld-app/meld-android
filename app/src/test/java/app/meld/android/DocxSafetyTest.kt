package app.meld.android

import app.meld.android.engine.DocxReader
import app.meld.android.engine.parseDocxXml
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class DocxSafetyTest {
    private fun zipOf(vararg parts: Pair<String, Int>): File {
        val file = File.createTempFile("docx", ".zip").apply { deleteOnExit() }
        ZipOutputStream(file.outputStream()).use { out ->
            parts.forEach { (name, size) ->
                out.putNextEntry(ZipEntry(name))
                out.write(ByteArray(size))
                out.closeEntry()
            }
        }
        return file
    }

    @Test
    fun parsesNormalXml() {
        assertEquals("w:document", parseDocxXml("<w:document/>".toByteArray()).tagName)
    }

    @Test
    fun rejectsDoctype() {
        val xml = "<!DOCTYPE a [<!ENTITY b \"c\">]><a>&b;</a>"
        assertThrows(IllegalArgumentException::class.java) { parseDocxXml(xml.toByteArray()) }
        assertThrows(IllegalArgumentException::class.java) {
            parseDocxXml(xml.toByteArray(Charsets.UTF_16))
        }
    }

    @Test
    fun rejectsOversizedPart() {
        ZipFile(zipOf("a" to 2000)).use { zip ->
            assertThrows(IllegalArgumentException::class.java) {
                DocxReader(zip, maxEntryBytes = 1000).bytes("a")
            }
        }
    }

    @Test
    fun rejectsOversizedTotal() {
        ZipFile(zipOf("a" to 800, "b" to 800)).use { zip ->
            val reader = DocxReader(zip, maxTotalBytes = 1000)
            reader.bytes("a")
            reader.bytes("a")
            assertThrows(IllegalArgumentException::class.java) { reader.bytes("b") }
        }
    }
}
