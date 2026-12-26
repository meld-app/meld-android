package app.meld.android

import app.meld.android.engine.DocumentEngine
import app.meld.android.engine.ImageEngine
import app.meld.android.engine.MediaEngine
import app.meld.android.model.MeldCategory
import app.meld.android.model.MeldMode
import app.meld.android.model.MeldToolId
import app.meld.android.model.SelectedFileInfo
import app.meld.android.model.bidiIsolate
import app.meld.android.model.formatGroupedInt
import app.meld.android.model.middleEllipsize
import app.meld.android.ui.MeldAdaptiveLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.zip.ZipFile

class MeldEngineUnitTest {

    @Test
    fun toolCatalog_hasFullMacParitySuite() {
        assertTrue(MeldToolId.entries.size >= 38)
        assertTrue(MeldToolId.entries.any { it.mode == MeldMode.CONVERT && it.category == MeldCategory.IMAGE_STUDIO })
        assertTrue(MeldToolId.entries.any { it.mode == MeldMode.CONVERT && it.category == MeldCategory.PDF_DOCS })
        assertTrue(MeldToolId.entries.any { it.mode == MeldMode.TOOLS && it.category == MeldCategory.PDF_DOCS })
        assertTrue(MeldToolId.entries.any { it.mode == MeldMode.CONVERT && it.category == MeldCategory.SLIDES })
        assertTrue(MeldToolId.entries.any { it.mode == MeldMode.TOOLS && it.category == MeldCategory.SLIDES })

        assertTrue(MeldToolId.IMG_TO_WEBP.acceptsExtension("png"))
        assertTrue(MeldToolId.IMG_TO_PDF.acceptsExtension("jpg"))
        assertTrue(MeldToolId.PDF_TO_DOCX.acceptsExtension(".PDF"))
        assertTrue(MeldToolId.PDF_TO_HTML.acceptsExtension("pdf"))
        assertTrue(MeldToolId.COMPRESS_PDF.acceptsExtension("pdf"))
        assertTrue(MeldToolId.SPEED_2X.acceptsExtension("wav"))
        assertTrue(MeldToolId.PPTX_TO_PDF.acceptsExtension("pptx"))
        assertTrue(MeldToolId.PPTX_SANITIZE.acceptsExtension(".PPTX"))
        assertTrue(MeldToolId.PACK_ZIP.acceptsExtension("pptx"))
        assertTrue(MeldToolId.PPTX_SANITIZE.followUpTools().contains(MeldToolId.PPTX_TO_PDF))

        val pptxInfo = SelectedFileInfo(
            file = File("MELD_Deck_3Slides.pptx"),
            displayName = "MELD_Deck_3Slides.pptx",
            extension = "pptx",
            sizeBytes = 4096L,
            slideCount = 3
        )
        assertEquals("Deck", pptxInfo.cleanTitle)
        assertTrue(pptxInfo.formattedMetaLine.startsWith("3 slides"))
    }

    @Test
    fun csvToJson_convertsRowsAndPreservesNumbers() {
        val sampleCsv = """
            Name,Score,Status
            Alice,95,Passed
            Bob,88.5,"Passed, Honors"
        """.trimIndent()

        val (json, rowCount) = MediaEngine.csvStringToJson(sampleCsv)
        assertEquals(2, rowCount)
        assertTrue(json.contains("\"Name\": \"Alice\""))
        assertTrue(json.contains("\"Score\": 95"))
        assertTrue(json.contains("\"Status\": \"Passed, Honors\""))
    }

    @Test
    fun csvToMarkdownTable_formatsValidGithubTable() {
        val tempDir = Files.createTempDirectory("meld_test_md").toFile()
        val csvFile = File(tempDir, "grades.csv").apply {
            writeText("Student,Grade\nOm,A+\nAlice,A")
        }
        val mdFile = File(tempDir, "grades.md")
        val summary = MediaEngine.convertCsvToMarkdownTable(csvFile, mdFile)

        val mdText = mdFile.readText()
        assertTrue(summary.contains("2 CSV row(s)"))
        assertTrue(mdText.contains("| Student | Grade |"))
        assertTrue(mdText.contains("| --- | --- |"))
        assertTrue(mdText.contains("| Om | A+ |"))
        tempDir.deleteRecursively()
    }

    @Test
    fun speed2xAudio_producesValidHalfLengthWav() {
        val tempDir = Files.createTempDirectory("meld_test_wav").toFile()
        val inWav = File(tempDir, "input.wav")
        // 44 byte header + 2000 bytes PCM payload (1000 samples)
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte()
        header[1] = 'I'.code.toByte()
        val payload = ByteArray(2000) { idx -> (idx % 127).toByte() }
        inWav.writeBytes(header + payload)

        val outWav = File(tempDir, "output_2x.wav")
        val summary = MediaEngine.speed2xAudio(inWav, outWav)

        assertTrue(summary.contains("2.0x speed"))
        assertTrue(outWav.exists())
        val outBytes = outWav.readBytes()
        assertEquals('R'.code.toByte(), outBytes[0])
        assertEquals('I'.code.toByte(), outBytes[1])
        // 44 header + 500 16-bit samples = 1044 bytes
        assertEquals(1044, outBytes.size)
        tempDir.deleteRecursively()
    }

    @Test
    fun packToZip_archivesFileCleanly() {
        val tempDir = Files.createTempDirectory("meld_test_zip").toFile()
        val src = File(tempDir, "hello.txt").apply { writeText("MELD Offline Packaging") }
        val zipOut = File(tempDir, "hello.zip")

        MediaEngine.packToZip(src, zipOut)
        assertTrue(zipOut.exists())
        ZipFile(zipOut).use { zf ->
            val entry = zf.getEntry("hello.txt")
            assertTrue(entry != null)
            val content = zf.getInputStream(entry).bufferedReader().readText()
            assertEquals("MELD Offline Packaging", content)
        }
        tempDir.deleteRecursively()
    }

    @Test
    fun waveformEnvelope_normalizesIntoValidRange() {
        val dummyPcm = ByteArray(1024) { idx -> ((idx * 17) % 255).toByte() }
        val bars = MediaEngine.extractAmplitudeEnvelope(dummyPcm, 48)
        assertEquals(48, bars.size)
        assertTrue(bars.all { it in 0.05f..1.0f })
    }

    @Test
    fun qrMatrix21_preservesFinderCorners() {
        val v1Matrix = ImageEngine.buildQrMatrix21("https://meld.app")
        assertEquals(21, v1Matrix.size)
        assertEquals(21, v1Matrix[0].size)
        assertTrue(v1Matrix[0][0])
        assertTrue(v1Matrix[3][3])
        assertTrue(v1Matrix[0][20])
        assertTrue(v1Matrix[3][17])
        assertTrue(v1Matrix[20][0])
        assertTrue(v1Matrix[17][3])

        val v2Matrix = ImageEngine.buildQrMatrix21("https://github.com/meld-app")
        assertEquals(25, v2Matrix.size)
        assertEquals(25, v2Matrix[0].size)
        assertTrue(v2Matrix[0][0])
        assertTrue(v2Matrix[0][24])
        assertTrue(v2Matrix[24][0])
    }

    @Test
    fun byteFormatter_formatsHumanReadableSizes() {
        assertEquals("512 B", SelectedFileInfo.formatByteCount(512))
        assertEquals("2.0 KB", SelectedFileInfo.formatByteCount(2048))
    }

    @Test
    fun emptyExtension_isNotMarkedCompatible() {
        assertFalse(MeldToolId.COMPRESS_PDF.acceptsExtension(""))
        assertFalse(MeldToolId.REMOVE_BG.acceptsExtension("pdf"))
    }

    @Test
    fun speed2xAudio_preservesStereo44kHzAndFindsDataSubchunk() {
        val tempDir = Files.createTempDirectory("meld_test_stereo").toFile()
        val inWav = File(tempDir, "stereo44.wav")
        // Build RIFF WAVE header + JUNK chunk + fmt chunk + data chunk (44100 Hz, 2ch, 16-bit)
        val payload = ByteArray(1600) { idx -> (idx % 99).toByte() }
        val junkChunkSize = 12
        val totalBytes = 44 + 8 + junkChunkSize + payload.size
        val bb = ByteBuffer.allocate(totalBytes).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray())
        bb.putInt(totalBytes - 8)
        bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray())
        bb.putInt(16)
        bb.putShort(1) // PCM
        bb.putShort(2) // Stereo
        bb.putInt(44100)
        bb.putInt(44100 * 4)
        bb.putShort(4)
        bb.putShort(16)
        bb.put("JUNK".toByteArray())
        bb.putInt(junkChunkSize)
        bb.put(ByteArray(junkChunkSize))
        bb.put("data".toByteArray())
        bb.putInt(payload.size)
        bb.put(payload)
        inWav.writeBytes(bb.array())

        val outWav = File(tempDir, "stereo_out.wav")
        val summary = MediaEngine.speed2xAudio(inWav, outWav)
        assertTrue(summary.contains("44100Hz"))
        assertTrue(summary.contains("Stereo"))

        val outBytes = outWav.readBytes()
        val outHdr = ByteBuffer.wrap(outBytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(2, outHdr.getShort(22).toInt())
        assertEquals(44100, outHdr.getInt(24))
        // 400 stereo frames * 4 bytes = 1600 -> halved -> 200 frames * 4 bytes = 800 bytes + 44 header
        assertEquals(844, outBytes.size)
        tempDir.deleteRecursively()
    }

    @Test
    fun followUpTools_neverSuggestsSelf() {
        MeldToolId.entries.forEach { tool ->
            assertFalse("${tool.name} should not suggest itself", tool.followUpTools().contains(tool))
        }
    }

    @Test
    fun speed2xAudio_handlesLargeMalformedRiffChunkSizeWithoutOverflow() {
        val tempDir = Files.createTempDirectory("meld_test_riff_overflow").toFile()
        val badWav = File(tempDir, "overflow.wav")
        val bb = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray())
        bb.putInt(36)
        bb.put("WAVE".toByteArray())
        bb.put("fmt ".toByteArray())
        bb.putInt(0x7FFFFFF8)
        bb.putShort(1)
        bb.putShort(1)
        bb.putInt(22050)
        bb.putInt(44100)
        bb.putShort(2)
        bb.putShort(16)
        bb.put("data".toByteArray())
        bb.putInt(0)
        badWav.writeBytes(bb.array())

        val outWav = File(tempDir, "overflow_out.wav")
        val summary = MediaEngine.speed2xAudio(badWav, outWav)
        assertTrue(summary.contains("2.0x speed"))
        assertTrue(outWav.exists())
        tempDir.deleteRecursively()
    }

    @Test
    fun csvStringToJson_escapesBackslashesControlCharsAndNonFiniteNumbers() {
        val csv = "k,path,f1,f2,zero\n1,C:\\\\dir\\a,NaN,Infinity,0"
        val (json, count) = MediaEngine.csvStringToJson(csv)
        assertEquals(1, count)
        assertTrue(json.contains("\"NaN\""))
        assertTrue(json.contains("\"Infinity\""))
        assertTrue(json.contains("\"zero\": 0"))
        assertTrue(json.contains("C:\\\\"))
    }

    @Test
    fun parseTabularRows_preservesRfc4180QuotesMultilineAndTsv() {
        val rfc = MediaEngine.parseTabularRows("\"He said \"\"hi\"\"\",next\n\"line1\nline2\",ok")
        assertEquals(2, rfc.size)
        assertEquals("He said \"hi\"", rfc[0][0])
        assertEquals("line1\nline2", rfc[1][0])

        val tsv = MediaEngine.parseTabularRows("c1\tc2\nv1\tv2", '\t')
        assertEquals(2, tsv.size)
        assertEquals(listOf("v1", "v2"), tsv[1])
    }

    @Test
    fun csvToMarkdownTable_escapesPipesAndLinks() {
        val tempDir = Files.createTempDirectory("meld_test_md_inj").toFile()
        val csvFile = File(tempDir, "notes.csv").apply {
            writeText("User,Note\nAlice,\"a | b | [link](https://example.invalid)\"")
        }
        val mdFile = File(tempDir, "notes.md")
        MediaEngine.convertCsvToMarkdownTable(csvFile, mdFile)
        val mdText = mdFile.readText()
        assertTrue(mdText.contains("a \\| b \\| \\[link\\](https://example.invalid)"))
        tempDir.deleteRecursively()
    }

    @Test
    fun waveformEnvelope_evenStepPreventsByteSwappedAmplitudeSpike() {
        val wavOdd = ByteArray(44 + 288)
        wavOdd[0] = 'R'.code.toByte()
        wavOdd[1] = 'I'.code.toByte()
        for (i in 44 until wavOdd.size step 2) {
            wavOdd[i] = 1
            wavOdd[i + 1] = 0
        }
        val bars = MediaEngine.extractAmplitudeEnvelope(wavOdd, 96)
        assertEquals(bars[0], bars[1], 0.001f)
        assertEquals(bars[1], bars[2], 0.001f)
    }

    @Test
    fun qrMatrix_preservesWhiteFinderSeparatorsAndEncodesDistinctInputs() {
        val qr1 = ImageEngine.buildQrMatrix21("https://github.com/meld-app")
        val qr2 = ImageEngine.buildQrMatrix21("https://example.com/other")
        val n = qr1.size
        assertTrue(n >= 21)
        // Top-left 1-module white separator row (row 7 cols 0..7) and col (col 7 rows 0..7)
        for (i in 0..7) {
            assertFalse("Separator cell (7,$i) must be white", qr1[7][i])
            assertFalse("Separator cell ($i,7) must be white", qr1[i][7])
        }
        var diff = 0
        for (r in 0 until minOf(qr1.size, qr2.size)) {
            for (c in 0 until minOf(qr1.size, qr2.size)) {
                if (qr1[r][c] != qr2[r][c]) diff++
            }
        }
        assertTrue("QR payload variation should change matrix bits", diff > 20)
    }

    @Test
    fun packToZip_rejectsMissingInputWithoutCreatingEmptyZip() {
        val tempDir = Files.createTempDirectory("meld_test_missing_zip").toFile()
        val missing = File(tempDir, "does_not_exist.txt")
        val outZip = File(tempDir, "out.zip")
        var threw = false
        try {
            MediaEngine.packToZip(missing, outZip)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
        assertFalse(outZip.exists())
        tempDir.deleteRecursively()
    }

    @Test
    fun scrubPdfInfoValues_erasesProducerWhilePreservingByteLength() {
        val fakePdf = "%PDF-1.4\n1 0 obj\n<< /Producer (Skia/PDF m120) /CreationDate (D:20261112) >>\nendobj\n"
            .toByteArray(StandardCharsets.ISO_8859_1)
        val scrubbed = DocumentEngine.scrubPdfInfoValues(fakePdf)
        assertEquals(fakePdf.size, scrubbed.size)
        val asText = String(scrubbed, StandardCharsets.ISO_8859_1)
        assertFalse(asText.contains("Skia/PDF"))
        assertFalse(asText.contains("20261112"))
    }

    @Test
    fun escapeXml_stripsIllegalXml10ControlChars() {
        val raw = "A\u0001\u0008B&C<D>\t\n"
        val escaped = DocumentEngine.escapeXml(raw)
        assertEquals("AB&amp;C&lt;D&gt;\t\n", escaped)
    }

    @Test
    fun extensionParity_allImageAndAudioToolsAligned() {
        listOf(
            MeldToolId.IMG_TO_JPG,
            MeldToolId.IMG_TO_PNG,
            MeldToolId.IMG_TO_WEBP,
            MeldToolId.IMG_TO_BMP,
            MeldToolId.IMG_TO_TIFF,
            MeldToolId.IMG_TO_PDF
        ).forEach { tool ->
            assertTrue("${tool.name} should accept .tif", tool.acceptsExtension("tif"))
        }
        assertEquals(MeldToolId.VISUALIZE.supportedExtensions, MeldToolId.SPEED_2X.supportedExtensions)
    }

    @Test
    fun buildUniqueZipEntryNames_sanitizesPathsAndDeduplicatesCaseInsensitively() {
        val unique = MediaEngine.buildUniqueZipEntryNames(
            listOf(
                "folder/sub/report.pdf",
                "other\\REPORT.PDF",
                "..",
                ".",
                "notes\u0001.txt",
                "notes.txt",
                "NOTES.txt"
            )
        )
        assertEquals(
            listOf(
                "report.pdf",
                "REPORT_2.PDF",
                "archived_file_3",
                "archived_file_4",
                "notes_.txt",
                "notes.txt",
                "NOTES_2.txt"
            ),
            unique
        )
    }

    @Test
    fun packFilesAndEntriesToZip_writesAllEntriesAndRejectsMissingInput() {
        val tempDir = Files.createTempDirectory("meld_test_multi_zip").toFile()
        try {
            val docA = File(tempDir, "notes.txt").apply { writeText("alpha") }
            val subDir = File(tempDir, "nested").apply { mkdirs() }
            val docB = File(subDir, "notes.txt").apply { writeText("beta") }
            val outZip = File(tempDir, "bundle.zip")

            MediaEngine.packEntriesToZip(
                listOf(
                    MediaEngine.ZipInputEntry(docA, "notes.txt"),
                    MediaEngine.ZipInputEntry(docB, "notes.txt")
                ),
                outZip
            )

            assertTrue(outZip.exists())
            java.util.zip.ZipFile(outZip).use { zip ->
                val names = zip.entries().toList().map { it.name }
                assertEquals(listOf("notes.txt", "notes_2.txt"), names)
                assertEquals("alpha", zip.getInputStream(zip.getEntry("notes.txt")).bufferedReader().readText())
                assertEquals("beta", zip.getInputStream(zip.getEntry("notes_2.txt")).bufferedReader().readText())
            }

            val packFilesZip = File(tempDir, "multi.zip")
            MediaEngine.packFilesToZip(listOf(docA, docB), packFilesZip)
            java.util.zip.ZipFile(packFilesZip).use { zip ->
                assertEquals(2, zip.size())
            }

            val missing = File(tempDir, "missing.txt")
            val abortedZip = File(tempDir, "aborted.zip")
            var threw = false
            try {
                MediaEngine.packFilesToZip(listOf(docA, missing), abortedZip)
            } catch (_: IllegalArgumentException) {
                threw = true
            }
            assertTrue(threw)
            assertFalse(abortedZip.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun collageGridLayoutAndCenterCropBounds_coverExpectedCounts() {
        assertEquals(2 to 2, ImageEngine.collageGridLayout(1))
        assertEquals(2 to 1, ImageEngine.collageGridLayout(2))
        assertEquals(2 to 2, ImageEngine.collageGridLayout(3))
        assertEquals(2 to 2, ImageEngine.collageGridLayout(4))
        assertEquals(3 to 2, ImageEngine.collageGridLayout(5))
        assertEquals(3 to 2, ImageEngine.collageGridLayout(6))
        assertEquals(3 to 3, ImageEngine.collageGridLayout(7))
        assertEquals(3 to 3, ImageEngine.collageGridLayout(9))

        val wideCrop = ImageEngine.computeCenterCropBounds(srcWidth = 1600, srcHeight = 900)
        assertEquals(ImageEngine.CropBounds(left = 350, top = 0, right = 1250, bottom = 900), wideCrop)

        val tallCrop = ImageEngine.computeCenterCropBounds(srcWidth = 900, srcHeight = 1600)
        assertEquals(ImageEngine.CropBounds(left = 0, top = 350, right = 900, bottom = 1250), tallCrop)

        val squareCrop = ImageEngine.computeCenterCropBounds(srcWidth = 800, srcHeight = 800)
        assertEquals(ImageEngine.CropBounds(left = 0, top = 0, right = 800, bottom = 800), squareCrop)
    }

    @Test
    fun batchQueueMetadata_matchesSupportedToolsAndLimits() {
        assertTrue(MeldToolId.PDF_MERGE.supportsBatchQueue)
        assertTrue(MeldToolId.COLLAGE.supportsBatchQueue)
        assertTrue(MeldToolId.PACK_ZIP.supportsBatchQueue)
        assertFalse(MeldToolId.IMG_TO_PNG.supportsBatchQueue)

        assertEquals(12, MeldToolId.PDF_MERGE.maxBatchCount)
        assertEquals(9, MeldToolId.COLLAGE.maxBatchCount)
        assertEquals(12, MeldToolId.PACK_ZIP.maxBatchCount)
    }

    @Test
    fun floodFillRemoveBg_stripsOuterBackdropAndProtectsEnclosedInteriorWhite() {
        fun argb(a: Int, r: Int, g: Int, b: Int): Int =
            ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

        val w = 7
        val h = 7
        val bgWhite = argb(255, 248, 248, 248)
        val coralOutline = argb(255, 230, 80, 30)
        val interiorHighlight = argb(255, 250, 250, 250)
        val pixels = IntArray(w * h) { bgWhite }

        for (y in 1..5) {
            for (x in 1..5) {
                val isContour = x == 1 || x == 5 || y == 1 || y == 5
                pixels[y * w + x] = if (isContour) coralOutline else interiorHighlight
            }
        }

        val stripped = ImageEngine.applyFloodFillBackgroundRemoval(pixels, w, h, tolerance = 42)
        // Outer perimeter ring of 7x7 minus inner 5x5 = 49 - 25 = 24 background pixels
        assertEquals(24, stripped)
        assertEquals(0, (pixels[0] ushr 24) and 0xFF)
        assertEquals(0, (pixels[6 * w + 6] ushr 24) and 0xFF)
        // Foreground contour and interior white pixels inside the closed outline stay opaque
        assertEquals(255, (pixels[1 * w + 1] ushr 24) and 0xFF)
        assertEquals(255, (pixels[3 * w + 3] ushr 24) and 0xFF)
        assertEquals(255, (pixels[2 * w + 4] ushr 24) and 0xFF)
    }

    @Test
    fun floodFillRemoveBg_handlesSubtleGradientBackdropWithoutEatingDarkSubject() {
        fun argb(a: Int, r: Int, g: Int, b: Int): Int =
            ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

        val w = 7
        val h = 7
        val pixels = IntArray(w * h) { idx ->
            val y = idx / w
            val v = (246 - y * 4).coerceIn(0, 255)
            argb(255, v, v, v)
        }
        val subjectColor = argb(255, 28, 34, 48)
        for (y in 2..4) {
            for (x in 2..4) {
                pixels[y * w + x] = subjectColor
            }
        }

        val stripped = ImageEngine.applyFloodFillBackgroundRemoval(pixels, w, h, tolerance = 35)
        // All 40 surrounding gradient backdrop pixels are stripped; 9 center subject pixels stay opaque
        assertEquals(40, stripped)
        assertEquals(0, (pixels[6 * w] ushr 24) and 0xFF)
        assertEquals(255, (pixels[3 * w + 3] ushr 24) and 0xFF)
    }

    @Test
    fun buildPdfImagePageEntryName_padsPageNumbersAndNormalizesFormat() {
        assertEquals(
            "Lecture_Deck_page_01.png",
            DocumentEngine.buildPdfImagePageEntryName("Lecture Deck", 0, 4, "png")
        )
        assertEquals(
            "Lecture_Deck_page_04.jpg",
            DocumentEngine.buildPdfImagePageEntryName("dir/Lecture Deck", 3, 4, "jpeg")
        )
        assertEquals(
            "Annual_Report_page_005.jpg",
            DocumentEngine.buildPdfImagePageEntryName("Annual Report", 4, 120, "jpg")
        )
    }

    @Test
    fun followUpTools_adaptsToZipOutputForMultiPagePdfImageExport() {
        assertTrue(MeldToolId.PDF_TO_PNG.followUpTools("png").contains(MeldToolId.COMPRESS))
        assertEquals(listOf(MeldToolId.UNZIP), MeldToolId.PDF_TO_PNG.followUpTools("zip"))
    }

    @Test
    fun pdfTextExtractor_decodesFlateStreamsLiteralArraysAndToUnicodeCMap() {
        fun deflate(bytes: ByteArray): ByteArray {
            val comp = java.util.zip.Deflater()
            comp.setInput(bytes)
            comp.finish()
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(256)
            while (!comp.finished()) {
                val n = comp.deflate(buf)
                out.write(buf, 0, n)
            }
            comp.end()
            return out.toByteArray()
        }

        val page1Stream = "BT\n/F1 14 Tf\n72 720 Td\n(Hello MELD) Tj\n0 -20 Td\n[(Local ) -220 (Extraction)] TJ\nET\n"
            .toByteArray(java.nio.charset.StandardCharsets.ISO_8859_1)

        // Skia-style glyph IDs mapped via ToUnicode bfchar/bfrange (<01>='M', <02>='E', <03>='L', <04>='D', <05>=' ', <10..12>='0..2')
        val cmap = """
            /CIDInit /ProcSet findresource begin
            12 dict begin
            begincmap
            1 begincodespacerange <00> <FF> endcodespacerange
            5 beginbfchar
            <01> <004D>
            <02> <0045>
            <03> <004C>
            <04> <0044>
            <05> <0020>
            endbfchar
            1 beginbfrange
            <10> <12> <0030>
            endbfrange
            endcmap
        """.trimIndent().toByteArray(java.nio.charset.StandardCharsets.ISO_8859_1)

        val page2Flate = deflate(
            "BT\n/F4 18 Tf\n1 0 0 -1 0 0 Tm\n72 -102 Td <01> Tj\n16 0 Td <02> Tj\n10 0 Td <03> Tj\n10 0 Td <04> Tj\n10 0 Td <05> Tj\n5 0 Td <12> Tj\nET\n"
                .toByteArray(java.nio.charset.StandardCharsets.ISO_8859_1)
        )

        val pdf = java.io.ByteArrayOutputStream()
        fun w(s: String) = pdf.write(s.toByteArray(java.nio.charset.StandardCharsets.ISO_8859_1))
        w("%PDF-1.4\n")
        w("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        w("2 0 obj\n<< /Type /Pages /Kids [3 0 R 4 0 R] /Count 2 >>\nendobj\n")
        w("3 0 obj\n<< /Type /Page /Parent 2 0 R /Contents 5 0 R >>\nendobj\n")
        w("4 0 obj\n<< /Type /Page /Parent 2 0 R /Resources << /Font << /F4 6 0 R >> >> /Contents 8 0 R >>\nendobj\n")
        w("5 0 obj\n<< /Length ${page1Stream.size} >>\nstream\n")
        pdf.write(page1Stream)
        w("\nendstream\nendobj\n")
        w("6 0 obj\n<< /Type /Font /Subtype /Type3 /ToUnicode 7 0 R >>\nendobj\n")
        w("7 0 obj\n<< /Length ${cmap.size} >>\nstream\n")
        pdf.write(cmap)
        w("\nendstream\nendobj\n")
        w("8 0 obj\n<< /Filter /FlateDecode /Length ${page2Flate.size} >>\nstream\n")
        pdf.write(page2Flate)
        w("\nendstream\nendobj\n%%EOF\n")

        val pages = app.meld.android.engine.PdfTextExtractor.extractPagesFromBytes(pdf.toByteArray())
        assertEquals(2, pages.size)
        assertTrue(pages[0].contains("Hello MELD"))
        assertTrue(pages[0].contains("Local Extraction"))
        assertEquals("MELD 2", pages[1])
    }

    @Test
    fun processingProgress_clampsFractionSafelyAcrossBounds() {
        assertEquals(0f, app.meld.android.model.ProcessingProgress(1, 0).fraction, 0.0001f)
        assertEquals(0f, app.meld.android.model.ProcessingProgress(-2, 4).fraction, 0.0001f)
        assertEquals(0.5f, app.meld.android.model.ProcessingProgress(2, 4).fraction, 0.0001f)
        assertEquals(1f, app.meld.android.model.ProcessingProgress(7, 4).fraction, 0.0001f)
    }

    @Test
    fun homeLayoutConfig_supportsSwapReorderAddRemoveAndPersistenceRoundTrip() {
        val defaultConfig = app.meld.android.model.HomeLayoutConfig()
        assertEquals(
            Triple(MeldToolId.COMPRESS_PDF, MeldToolId.HANDOUT, MeldToolId.PDF_EXTRACT),
            defaultConfig.resolveQuickTools("pdf")
        )
        val defaultPdfGrid = defaultConfig.resolveGridTools("pdf", 4)
        assertEquals(
            listOf(MeldToolId.PDF_TO_PNG, MeldToolId.PDF_TO_JPG, MeldToolId.PDF_TO_MD, MeldToolId.PDF_TO_HTML),
            defaultPdfGrid
        )

        // Swap HTML export in grid slot 3 for PPTX to PDF
        val replacedHtmlWithPptx = defaultConfig.swapGridTool(3, MeldToolId.PPTX_TO_PDF, currentExt = "pdf")
        assertTrue(replacedHtmlWithPptx.isCustom)
        assertEquals(
            listOf(MeldToolId.PDF_TO_PNG, MeldToolId.PDF_TO_JPG, MeldToolId.PDF_TO_MD, MeldToolId.PPTX_TO_PDF),
            replacedHtmlWithPptx.resolveGridTools("png", 4)
        )
        // Custom quick tools also stay fixed globally across extensions
        assertEquals(
            Triple(MeldToolId.COMPRESS_PDF, MeldToolId.HANDOUT, MeldToolId.PDF_EXTRACT),
            replacedHtmlWithPptx.resolveQuickTools("png")
        )

        // Swapping a quick slot with an existing grid tool trades places without duplicates
        val swappedQuickAndGrid = replacedHtmlWithPptx.swapQuickTool(0, MeldToolId.PPTX_TO_PDF, currentExt = "pdf")
        assertEquals(MeldToolId.PPTX_TO_PDF, swappedQuickAndGrid.quickTools[0])
        assertEquals(MeldToolId.COMPRESS_PDF, swappedQuickAndGrid.gridTools[3])

        // Reordering, removing, adding
        val movedUp = swappedQuickAndGrid.moveQuickTool(2, -1)
        assertEquals(MeldToolId.PDF_EXTRACT, movedUp.quickTools[1])
        val removed = movedUp.removeGridTool(MeldToolId.PDF_TO_MD)
        assertFalse(removed.gridTools.contains(MeldToolId.PDF_TO_MD))
        val added = removed.addGridTool(MeldToolId.REMOVE_BG)
        assertTrue(added.gridTools.contains(MeldToolId.REMOVE_BG))

        // SharedPreferences CSV round-trip ignores corrupt tokens & restores exact custom layout
        val quickCsv = app.meld.android.model.HomeLayoutConfig.serializeTools(added.quickTools)
        val gridCsv = app.meld.android.model.HomeLayoutConfig.serializeTools(added.gridTools) + ",UNKNOWN_TOOL"
        val restored = app.meld.android.model.HomeLayoutConfig.fromPreferences(true, quickCsv, gridCsv)
        assertTrue(restored.isCustom)
        assertEquals(added.quickTools, restored.quickTools)
        assertEquals(added.gridTools, restored.gridTools)
    }

    @Test
    fun imageToPdf_supportsBatchQueueUpToTwelvePhotos() {
        assertTrue(MeldToolId.IMG_TO_PDF.supportsBatchQueue)
        assertEquals(12, MeldToolId.IMG_TO_PDF.maxBatchCount)
    }

    @Test
    fun conversionResult_serializeAndDeserializeRoundTripFiltersMissingFiles() {
        val dir = java.nio.file.Files.createTempDirectory("meld_recents").toFile()
        try {
            val f1 = File(dir, "deck.pdf").apply { writeText("%PDF-1.4 mock") }
            val f2 = File(dir, "missing.png")
            val r1 = app.meld.android.model.ConversionResult(
                tool = MeldToolId.PPTX_TO_PDF,
                outputFile = f1,
                inputSizeBytes = 2048L,
                outputSizeBytes = f1.length(),
                summary = "Exported 3 slides cleanly | no delimiter issues",
                durationMs = 42L,
                createdAtEpochMs = 1700000000000L
            )
            val r2 = app.meld.android.model.ConversionResult(
                tool = MeldToolId.REMOVE_BG,
                outputFile = f2,
                inputSizeBytes = 5000L,
                outputSizeBytes = 1200L,
                summary = "Gone file",
                durationMs = 15L,
                createdAtEpochMs = 1700000001000L
            )
            val encoded = app.meld.android.model.ConversionResult.serializeList(listOf(r1, r2))
            val decoded = app.meld.android.model.ConversionResult.deserializeList(encoded)
            assertEquals(1, decoded.size)
            assertEquals(MeldToolId.PPTX_TO_PDF, decoded[0].tool)
            assertEquals(f1.absolutePath, decoded[0].outputFile.absolutePath)
            assertEquals(r1.summary, decoded[0].summary)
            assertEquals(1700000000000L, decoded[0].createdAtEpochMs)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun sanitizeOutputBaseName_stripsPathTraversalAndUnsafeCharacters() {
        assertEquals("Quarterly_Report_v2", app.meld.android.model.ConversionResult.sanitizeOutputBaseName("  Quarterly/Report:v2*  "))
        assertEquals("clean_name", app.meld.android.model.ConversionResult.sanitizeOutputBaseName("..clean  name.."))
        assertEquals("", app.meld.android.model.ConversionResult.sanitizeOutputBaseName("///...***"))
    }

    @Test
    fun meldThemeMode_fromPrefParsesSafelyWithFallback() {
        assertEquals(app.meld.android.model.MeldThemeMode.DARK, app.meld.android.model.MeldThemeMode.fromPref("dark"))
        assertEquals(app.meld.android.model.MeldThemeMode.LIGHT, app.meld.android.model.MeldThemeMode.fromPref("LIGHT"))
        assertEquals(app.meld.android.model.MeldThemeMode.SYSTEM, app.meld.android.model.MeldThemeMode.fromPref(null))
        assertEquals(app.meld.android.model.MeldThemeMode.SYSTEM, app.meld.android.model.MeldThemeMode.fromPref("unknown_mode"))
    }

    @Test
    fun selectedFileInfo_cleanTitleAndFormattedMetaLineCoverAllModes() {
        val singleSlide = SelectedFileInfo(
            file = File("MELD_Pitch_1Slide.pptx"),
            displayName = "MELD_Pitch_1Slide.pptx",
            extension = "pptx",
            sizeBytes = 2L * 1024L * 1024L,
            slideCount = 1
        )
        assertEquals("Pitch 1Slide", singleSlide.cleanTitle)
        assertEquals("1 slide · 2.00 MB", singleSlide.formattedMetaLine)

        val multiPage = SelectedFileInfo(
            file = File("MELD_Lecture_Deck_4Pages.pdf"),
            displayName = "MELD_Lecture_Deck_4Pages.pdf",
            extension = "pdf",
            sizeBytes = 1536L,
            pageCount = 4
        )
        assertEquals("Lecture Deck", multiPage.cleanTitle)
        assertEquals("4 pages · 1.5 KB", multiPage.formattedMetaLine)

        val imageFile = SelectedFileInfo(
            file = File("MELD_.png"),
            displayName = "MELD_.png",
            extension = "png",
            sizeBytes = 512L
        )
        assertEquals("MELD_.png", imageFile.cleanTitle)
        assertEquals("PNG · 512 B", imageFile.formattedMetaLine)
    }

    @Test
    fun homeLayoutConfig_defaultTriplesAndCapacityCapsHoldAcrossExtensions() {
        assertEquals(
            Triple(MeldToolId.PPTX_TO_PDF, MeldToolId.PPTX_HANDOUT, MeldToolId.PPTX_SANITIZE),
            app.meld.android.model.HomeLayoutConfig.defaultQuickTripleForExtension("PPTX")
        )
        assertEquals(
            Triple(MeldToolId.COMPRESS, MeldToolId.REMOVE_BG, MeldToolId.IMG_TO_PDF),
            app.meld.android.model.HomeLayoutConfig.defaultQuickTripleForExtension("webp")
        )
        assertEquals(
            Triple(MeldToolId.VISUALIZE, MeldToolId.SPEED_2X, MeldToolId.PACK_ZIP),
            app.meld.android.model.HomeLayoutConfig.defaultQuickTripleForExtension("wav")
        )
        assertEquals(
            Triple(MeldToolId.SHEET_TO_PDF, MeldToolId.SHEET_TO_MD, MeldToolId.TABLE_CONVERT),
            app.meld.android.model.HomeLayoutConfig.defaultQuickTripleForExtension("csv")
        )

        val grid = app.meld.android.model.HomeLayoutConfig.defaultGridToolsForExtension("pdf", 4)
        assertEquals(4, grid.size)
        assertFalse(grid.contains(MeldToolId.SCAN_QR))
        assertFalse(grid.contains(MeldToolId.COMPRESS_PDF))

        // Disabled custom flag restores defaults regardless of stale CSV strings
        val nonCustom = app.meld.android.model.HomeLayoutConfig.fromPreferences(
            isCustom = false,
            quickCsv = "PPTX_TO_PDF,REMOVE_BG,PACK_ZIP",
            gridCsv = "IMG_TO_JPG"
        )
        assertFalse(nonCustom.isCustom)
        assertEquals(app.meld.android.model.HomeLayoutConfig.DEFAULT_QUICK_TOOLS, nonCustom.quickTools)

        // Adding beyond MAX_HOME_GRID_TOOLS is a no-op
        var fullConfig = app.meld.android.model.HomeLayoutConfig(isCustom = true)
        MeldToolId.entries.forEach { tool ->
            fullConfig = fullConfig.addGridTool(tool)
        }
        assertEquals(app.meld.android.model.HomeLayoutConfig.MAX_HOME_GRID_TOOLS, fullConfig.gridTools.size)
        assertTrue(fullConfig.gridTools.none { it in fullConfig.quickTools })
    }

    @Test
    fun conversionResult_deserializeSkipsMalformedDuplicatesAndCapsAtMaxRecent() {
        val dir = Files.createTempDirectory("meld_recents_cap").toFile()
        try {
            val results = (1..15).map { idx ->
                val f = File(dir, "out_$idx.txt").apply { writeText("item $idx") }
                app.meld.android.model.ConversionResult(
                    tool = MeldToolId.PDF_TO_TXT,
                    outputFile = f,
                    inputSizeBytes = 100L * idx,
                    outputSizeBytes = f.length(),
                    summary = "Item $idx",
                    durationMs = idx.toLong(),
                    createdAtEpochMs = 1_700_000_000_000L + idx
                )
            }
            val encoded = app.meld.android.model.ConversionResult.serializeList(results)
            val noisyPayload = listOf(
                "",
                "bad|line",
                "UNKNOWN_TOOL|${results[0].outputFile.absolutePath}|1|1|1|1|YQ",
                encoded,
                // Duplicate of item 1 should be deduplicated if within cap
                encoded.lineSequence().first()
            ).joinToString("\n")

            val decoded = app.meld.android.model.ConversionResult.deserializeList(noisyPayload)
            assertEquals(app.meld.android.model.ConversionResult.MAX_RECENT_ITEMS, decoded.size)
            assertEquals("out_1.txt", decoded.first().outputFile.name)
            assertEquals("out_12.txt", decoded.last().outputFile.name)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun toolMatchesQuery_supportsExtensionsSynonymsMultiTokenAndMisses() {
        val csvHits = MeldToolId.entries.filter { it.matchesQuery("csv", "", "", "") }
        assertTrue(csvHits.containsAll(listOf(MeldToolId.SHEET_TO_PDF, MeldToolId.SHEET_TO_MD, MeldToolId.TABLE_CONVERT)))
        assertEquals(
            setOf(
                MeldToolId.SCAN_QR,
                MeldToolId.SHEET_TO_PDF,
                MeldToolId.SHEET_TO_MD,
                MeldToolId.TABLE_CONVERT,
                MeldToolId.PACK_ZIP
            ),
            csvHits.toSet()
        )

        val pptxHits = MeldToolId.entries.filter { it.matchesQuery("pptx", "", "", "") }
        assertTrue(pptxHits.containsAll(MeldToolId.entries.filter { it.category == MeldCategory.SLIDES }))
        assertFalse(pptxHits.contains(MeldToolId.COMPRESS_PDF))

        val exifHits = MeldToolId.entries.filter { it.matchesQuery("exif", "", "", "") }
        assertTrue(exifHits.contains(MeldToolId.STRIP_EXIF))
        assertTrue(exifHits.contains(MeldToolId.STRIP_PDF_META))
        assertFalse(exifHits.contains(MeldToolId.SCAN_QR))

        val shrinkHits = MeldToolId.entries.filter { it.matchesQuery("shrink", "", "", "") }
        assertEquals(
            setOf(MeldToolId.COMPRESS, MeldToolId.COMPRESS_PDF, MeldToolId.RESIZE_IMAGE),
            shrinkHits.toSet()
        )

        assertTrue(MeldToolId.PDF_TO_MD.matchesQuery("pdf markdown", "PDF to Markdown", "Export markdown", "MD"))
        assertFalse(MeldToolId.PDF_TO_TXT.matchesQuery("pdf markdown", "PDF to Text", "Extract text", "TXT"))
        assertFalse(MeldToolId.SHEET_TO_MD.matchesQuery("pdf markdown", "Table to MD", "Markdown table", "Markdown"))

        assertTrue(MeldToolId.entries.all { it.matchesQuery("   ", "", "", "") })
        assertTrue(MeldToolId.entries.none { it.matchesQuery("zzzznonexistent123", "Title", "Subtitle", "Badge") })
    }

    @Test
    fun middleEllipsize_trimsShortPreservesExtensionAndRespectsMinBounds() {
        assertEquals("short.pdf", "  short.pdf  ".middleEllipsize(34))
        assertEquals("1234567890", "1234567890".middleEllipsize(6))

        val longFilename = "Quarterly_Financial_Summary_2026_Final_Reviewed_v3.pptx"
        val ellipsized = longFilename.middleEllipsize(24)
        assertEquals(24, ellipsized.length)
        assertEquals("Quarterly_Finan…_v3.pptx", ellipsized)
        assertTrue(ellipsized.endsWith("_v3.pptx"))

        val minSeven = "abcdefghijk".middleEllipsize(7)
        assertEquals("abcd…jk", minSeven)
    }

    @Test
    fun bidiIsolate_wrapsNonEmptyAndLeavesEmptyUnchanged() {
        assertEquals("", "".bidiIsolate())
        assertEquals("\u2068ملف_اختبار.pdf\u2069", "ملف_اختبار.pdf".bidiIsolate())
        assertEquals("\u2068report.pdf\u2069", "report.pdf".bidiIsolate())
    }

    @Test
    fun formatGroupedInt_formatsUsingLocaleIntegerGrouping() {
        val expected = java.text.NumberFormat.getIntegerInstance().format(1234567)
        assertEquals(expected, formatGroupedInt(1234567))
        assertEquals("42", formatGroupedInt(42))
    }

    @Test
    fun isNarrowOrLargeFont_triggersOnNarrowWidthOr130FontScale() {
        assertFalse(MeldAdaptiveLayout.isNarrowOrLargeFont(widthDp = 360f, fontScale = 1.0f))
        assertFalse(MeldAdaptiveLayout.isNarrowOrLargeFont(widthDp = 411f, fontScale = 1.29f))
        assertTrue(MeldAdaptiveLayout.isNarrowOrLargeFont(widthDp = 359f, fontScale = 1.0f))
        assertTrue(MeldAdaptiveLayout.isNarrowOrLargeFont(widthDp = 411f, fontScale = 1.30f))
        assertTrue(MeldAdaptiveLayout.isNarrowOrLargeFont(widthDp = 320f, fontScale = 1.50f))
    }

    @Test
    fun extractZipSafely_extractsValidEntriesAndBlocksZipSlipTraversal() {
        val dir = Files.createTempDirectory("meld_unzip_test").toFile()
        try {
            val cleanZip = File(dir, "clean.zip")
            java.util.zip.ZipOutputStream(cleanZip.outputStream()).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("docs/"))
                zos.closeEntry()
                zos.putNextEntry(java.util.zip.ZipEntry("docs/note.txt"))
                zos.write("hello offline".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(java.util.zip.ZipEntry("data.csv"))
                zos.write("a,b\n1,2\n".toByteArray())
                zos.closeEntry()
            }

            val extractAllDir = File(dir, "out_all")
            val progressEvents = mutableListOf<Pair<Int, Int>>()
            val res = MediaEngine.extractZipSafely(cleanZip, extractAllDir) { cur, tot ->
                progressEvents += cur to tot
            }
            assertEquals(listOf(1 to 2, 2 to 2), progressEvents)
            assertEquals(2, res.extractedFiles.size)
            assertEquals("hello offline", File(extractAllDir, "docs/note.txt").readText())
            assertEquals("a,b\n1,2\n", File(extractAllDir, "data.csv").readText())

            val singleOut = File(dir, "single.txt")
            val bytes = MediaEngine.extractSingleZipEntry(cleanZip, "docs/note.txt", singleOut)
            assertEquals(13L, bytes)
            assertEquals("hello offline", singleOut.readText())

            val slipZip = File(dir, "evil_slip.zip")
            java.util.zip.ZipOutputStream(slipZip.outputStream()).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("../../outside.txt"))
                zos.write("pwned".toByteArray())
                zos.closeEntry()
            }
            val slipOutDir = File(dir, "out_slip")
            var threwZipSlip = false
            try {
                MediaEngine.extractZipSafely(slipZip, slipOutDir)
            } catch (_: IllegalArgumentException) {
                threwZipSlip = true
            }
            assertTrue("Zip Slip traversal must be blocked", threwZipSlip)
            assertFalse(File(dir, "outside.txt").exists())

            val absZip = File(dir, "evil_abs.zip")
            java.util.zip.ZipOutputStream(absZip.outputStream()).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("/etc/passwd"))
                zos.write("nope".toByteArray())
                zos.closeEntry()
            }
            var threwAbs = false
            try {
                MediaEngine.extractZipSafely(absZip, File(dir, "out_abs"))
            } catch (_: IllegalArgumentException) {
                threwAbs = true
            }
            assertTrue("Absolute ZIP entry path must be blocked", threwAbs)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun unzipAndHeicSupport_wiredAcrossModelsSearchAndFollowUps() {
        assertTrue(MeldToolId.UNZIP.acceptsExtension("zip"))
        assertFalse(MeldToolId.UNZIP.acceptsExtension("pdf"))
        assertTrue(MeldToolId.UNZIP.matchesQuery("unzip", "Unzip Archive", "", "Extract"))
        assertTrue(MeldToolId.UNZIP.matchesQuery("extract", "Unzip Archive", "", "Extract"))
        assertEquals(listOf(MeldToolId.UNZIP), MeldToolId.PACK_ZIP.followUpTools("zip"))

        val heicConvert = MeldToolId.entries.filter { it.acceptsExtension("heic") }
        assertTrue(
            heicConvert.containsAll(
                listOf(
                    MeldToolId.IMG_TO_JPG,
                    MeldToolId.IMG_TO_PNG,
                    MeldToolId.IMG_TO_PDF,
                    MeldToolId.COMPRESS,
                    MeldToolId.REMOVE_BG,
                    MeldToolId.STRIP_EXIF
                )
            )
        )
        assertTrue(MeldToolId.IMG_TO_JPG.matchesQuery("heic", "", "", ""))
        assertTrue(MeldToolId.STRIP_EXIF.matchesQuery("heif", "", "", ""))
        assertEquals(MeldToolId.UNZIP, app.meld.android.model.HomeLayoutConfig.defaultQuickTripleForExtension("zip").first)
    }

    @Test
    fun pdfOrganizeAndSignModels_bindPdfExtensionsAndSearch() {
        assertTrue(MeldToolId.PDF_ORGANIZE.acceptsExtension("pdf"))
        assertTrue(MeldToolId.SIGN_PDF.acceptsExtension("pdf"))
        assertFalse(MeldToolId.PDF_ORGANIZE.acceptsExtension("png"))

        assertTrue(MeldToolId.PDF_ORGANIZE.matchesQuery("rotate", "Organize PDF", "", "Pages"))
        assertTrue(MeldToolId.PDF_ORGANIZE.matchesQuery("reorder", "Organize PDF", "", "Pages"))
        assertTrue(MeldToolId.SIGN_PDF.matchesQuery("signature", "Sign PDF", "", "Sign"))

        val placements = app.meld.android.model.SignaturePlacement.entries
        assertEquals(3, placements.size)
        placements.forEach { slot ->
            assertTrue(slot.leftNorm in 0f..1f)
            assertTrue(slot.topNorm in 0f..1f)
            assertTrue(slot.leftNorm + slot.widthNorm <= 1f)
            assertTrue(slot.topNorm + slot.heightNorm <= 1f)
        }
    }

    @Test
    fun inferExtensionFromMime_handlesModernOfficeHeicCsvAndZipTypes() {
        assertEquals("heic", app.meld.android.ui.MeldViewModel.inferExtensionFromMime("image/heic"))
        assertEquals("heif", app.meld.android.ui.MeldViewModel.inferExtensionFromMime("image/HEIF; charset=utf-8"))
        assertEquals(
            "pptx",
            app.meld.android.ui.MeldViewModel.inferExtensionFromMime(
                "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            )
        )
        assertEquals(
            "xlsx",
            app.meld.android.ui.MeldViewModel.inferExtensionFromMime(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            )
        )
        assertEquals("csv", app.meld.android.ui.MeldViewModel.inferExtensionFromMime("text/csv"))
        assertEquals("csv", app.meld.android.ui.MeldViewModel.inferExtensionFromMime("text/comma-separated-values"))
        assertEquals("tsv", app.meld.android.ui.MeldViewModel.inferExtensionFromMime("text/tab-separated-values"))
        assertEquals("zip", app.meld.android.ui.MeldViewModel.inferExtensionFromMime("application/x-zip-compressed"))
    }

    @Test
    fun downmixPcm16ToStereo_averagesSixChannelsIntoTwoChannelFrames() {
        val frameCount = 2
        val inChannels = 6
        val pcm = ByteBuffer.allocate(frameCount * inChannels * 2).order(ByteOrder.LITTLE_ENDIAN)
        // Frame 0: left half [3000, 6000, 9000] -> avg 6000; right half [-3000, 0, 3000] -> avg 0
        listOf(3000, 6000, 9000, -3000, 0, 3000).forEach { pcm.putShort(it.toShort()) }
        // Frame 1: left half [1000, 1000, 1000] -> 1000; right half [-2000, -2000, -2000] -> -2000
        listOf(1000, 1000, 1000, -2000, -2000, -2000).forEach { pcm.putShort(it.toShort()) }

        val stereo = MediaEngine.downmixPcm16ToStereo(pcm.array(), pcm.array().size, inChannels)
        assertEquals(frameCount * 4, stereo.size)
        val out = ByteBuffer.wrap(stereo).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(6000.toShort(), out.short)
        assertEquals(0.toShort(), out.short)
        assertEquals(1000.toShort(), out.short)
        assertEquals((-2000).toShort(), out.short)
    }

    @Test
    fun xlsxReader_parsesSharedInlineBooleanNumericAndSparseColumns() {
        val dir = Files.createTempDirectory("meld_xlsx_test").toFile()
        try {
            val xlsxFile = File(dir, "budget.xlsx")
            val sharedStrings = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="2" uniqueCount="2">
                  <si><t>Item</t></si>
                  <si><t>Amount</t></si>
                </sst>
            """.trimIndent()
            val workbook = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets>
                </workbook>
            """.trimIndent()
            val rels = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                </Relationships>
            """.trimIndent()
            val sheet = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                  <sheetData>
                    <row r="1">
                      <c r="A1" t="s"><v>0</v></c>
                      <c r="B1" t="s"><v>1</v></c>
                      <c r="C1" t="inlineStr"><is><t>Paid</t></is></c>
                      <c r="D1" t="inlineStr"><is><t>Note</t></is></c>
                    </row>
                    <row r="2">
                      <c r="A2" t="inlineStr"><is><t>Hosting</t></is></c>
                      <c r="B2"><v>42.5</v></c>
                      <c r="C2" t="b"><v>1</v></c>
                      <c r="D2" t="inlineStr"><is><t>SparseOK</t></is></c>
                    </row>
                    <row r="3">
                      <c r="A3" t="inlineStr"><is><t>Domain</t></is></c>
                      <c r="D3" t="inlineStr"><is><t>OnlyColD</t></is></c>
                    </row>
                  </sheetData>
                </worksheet>
            """.trimIndent()

            java.util.zip.ZipOutputStream(xlsxFile.outputStream()).use { zos ->
                listOf(
                    "xl/sharedStrings.xml" to sharedStrings,
                    "xl/workbook.xml" to workbook,
                    "xl/_rels/workbook.xml.rels" to rels,
                    "xl/worksheets/sheet1.xml" to sheet
                ).forEach { (name, xml) ->
                    zos.putNextEntry(java.util.zip.ZipEntry(name))
                    zos.write(xml.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }

            val rows = app.meld.android.engine.XlsxReader.parseRows(xlsxFile)
            assertEquals(3, rows.size)
            assertEquals(listOf("Item", "Amount", "Paid", "Note"), rows[0])
            assertEquals(listOf("Hosting", "42.5", "TRUE", "SparseOK"), rows[1])
            assertEquals(listOf("Domain", "", "", "OnlyColD"), rows[2])
            assertEquals(26, app.meld.android.engine.XlsxReader.columnLettersToIndex("AA12"))

            val mdOut = File(dir, "budget.md")
            val mdSummary = MediaEngine.convertCsvToMarkdownTable(xlsxFile, mdOut)
            assertTrue(mdSummary.contains("XLSX"))
            assertTrue(mdOut.readText().contains("| Hosting | 42.5 | TRUE | SparseOK |"))

            val jsonOut = File(dir, "budget.json")
            MediaEngine.convertCsvToJson(xlsxFile, jsonOut)
            val jsonText = jsonOut.readText()
            assertTrue(jsonText.contains("\"Amount\": 42.5"))
            assertTrue(jsonText.contains("\"Note\": \"OnlyColD\""))

            assertTrue(MeldToolId.SHEET_TO_PDF.acceptsExtension("xlsx"))
            assertTrue(MeldToolId.SHEET_TO_MD.acceptsExtension("xlsx"))
            assertTrue(MeldToolId.TABLE_CONVERT.acceptsExtension("xlsx"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun inspectMetadata_detectsPdfInfoAndPptxAuthorNotesTags() {
        val dir = Files.createTempDirectory("meld_meta_test").toFile()
        try {
            val pdfFile = File(dir, "sample.pdf")
            pdfFile.writeText(
                "%PDF-1.4\n1 0 obj\n<< /Author (Alice Smith) /Producer (SecretTool 2.0) /Type /Metadata >>\nendobj\n"
            )
            val pdfTags = DocumentEngine.inspectPdfMetadata(pdfFile).toMap()
            assertEquals("Alice Smith", pdfTags["Author"])
            assertEquals("SecretTool 2.0", pdfTags["Producer"])
            assertTrue(pdfTags.containsKey("XMP"))

            val pptxFile = File(dir, "deck.pptx")
            java.util.zip.ZipOutputStream(pptxFile.outputStream()).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("docProps/core.xml"))
                zos.write("<cp:coreProperties><dc:creator>Bob Jones</dc:creator></cp:coreProperties>".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(java.util.zip.ZipEntry("docProps/app.xml"))
                zos.write("<Properties><Company>Acme Corp</Company></Properties>".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(java.util.zip.ZipEntry("ppt/notesSlides/notesSlide1.xml"))
                zos.write("<p:notes/>".toByteArray())
                zos.closeEntry()
            }
            val pptxTags = app.meld.android.engine.PptxEngine.inspectPptxMetadata(pptxFile).toMap()
            assertEquals("Bob Jones", pptxTags["Author"])
            assertEquals("Acme Corp", pptxTags["Company"])
            assertTrue(pptxTags["Speaker notes"]?.contains("1") == true)
        } finally {
            dir.deleteRecursively()
        }
    }
}
