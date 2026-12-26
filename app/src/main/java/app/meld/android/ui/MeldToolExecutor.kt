package app.meld.android.ui

import android.content.Context
import android.graphics.Bitmap
import app.meld.android.R
import app.meld.android.engine.DocumentEngine
import app.meld.android.engine.ImageEngine
import app.meld.android.engine.MediaEngine
import app.meld.android.engine.MeldNativeBridge
import app.meld.android.engine.PptxEngine
import app.meld.android.engine.SampleFileFactory
import app.meld.android.model.ConversionResult
import app.meld.android.model.MeldCategory
import app.meld.android.model.MeldToolId
import app.meld.android.model.PdfOrganizePageSpec
import app.meld.android.model.ProgressUnit
import app.meld.android.model.SelectedFileInfo
import java.io.File
import java.util.zip.ZipFile
import kotlin.math.roundToInt

/**
 * Stateless background execution helpers extracted from [MeldViewModel] so tool dispatch,
 * input coercion, and sample resolution remain cleanly modular.
 */
internal object MeldToolExecutor {

    private val VALID_EXT_REGEX = Regex("^[A-Za-z0-9]{1,8}$")

    fun runTool(
        context: Context,
        current: MeldUiState,
        tool: MeldToolId,
        outDir: File,
        reportProgress: (ProgressUnit, Int, Int) -> Unit,
        checkActive: () -> Unit
    ): ConversionResult {
        val startMs = System.currentTimeMillis()
        val opts = current.options
        val inputFile = current.selectedFile?.file ?: autoProvideSampleForTool(context, tool)
        val qrSlug = opts.qrPayloadText.trim().ifBlank { "meld.app" }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(24)
            .ifBlank { "qr" }

        val baseName = when {
            tool == MeldToolId.SCAN_QR -> "qr_$qrSlug"
            tool == MeldToolId.PDF_MERGE && current.stagedBatchFiles.isNotEmpty() ->
                "${current.stagedBatchFiles.first().file.nameWithoutExtension.ifBlank { "merged" }}_${current.stagedBatchFiles.size}files"
            tool == MeldToolId.COLLAGE && current.stagedBatchFiles.size > 1 ->
                "collage_${current.stagedBatchFiles.size}photos"
            tool == MeldToolId.IMG_TO_PDF && current.stagedBatchFiles.size > 1 ->
                "images_${current.stagedBatchFiles.size}pages"
            tool == MeldToolId.PACK_ZIP && current.stagedBatchFiles.size > 1 ->
                "meld_bundle_${current.stagedBatchFiles.size}files"
            else -> inputFile.nameWithoutExtension.ifBlank { "output" }
        }
        val uniqueTag = System.currentTimeMillis() % 100000L
        val outFile = File(outDir, "${baseName}_${tool.name.lowercase()}_${uniqueTag}.${tool.outputExtension}")
        var actualOutFile = outFile
        var batchRecordedInputSize: Long? = null

        val summary = when (tool) {
            MeldToolId.IMG_TO_JPG,
            MeldToolId.IMG_TO_PNG,
            MeldToolId.IMG_TO_WEBP,
            MeldToolId.IMG_TO_BMP,
            MeldToolId.IMG_TO_TIFF -> {
                val imgFile = ensureImageInput(context, inputFile)
                ImageEngine.convertFormat(imgFile, outFile, tool.outputExtension)
            }
            MeldToolId.IMG_TO_PDF -> {
                val inputs = current.stagedBatchFiles
                    .map { it.file }
                    .filter { it.isFile && MeldToolId.IMG_TO_PDF.acceptsExtension(it.extension) }
                    .take(MeldToolId.IMG_TO_PDF.maxBatchCount)
                require(inputs.isNotEmpty()) { context.getString(R.string.batch_empty_img_pdf) }
                batchRecordedInputSize = inputs.sumOf { it.length() }
                ImageEngine.convertImagesToPdf(inputs, outFile) { cur, tot ->
                    reportProgress(ProgressUnit.PHOTO, cur, tot)
                }
            }
            MeldToolId.REMOVE_BG -> {
                val imgFile = ensureImageInput(context, inputFile)
                ImageEngine.removeBackground(imgFile, outFile, opts.chromaTolerance)
            }
            MeldToolId.COMPRESS -> {
                val imgFile = ensureImageInput(context, inputFile)
                ImageEngine.compressToTargetKb(imgFile, outFile, opts.targetKb)
            }
            MeldToolId.RESIZE_IMAGE -> {
                val imgFile = ensureImageInput(context, inputFile)
                ImageEngine.resizeAndFrameImage(imgFile, outFile, opts.resizePercent, opts.addStudioFrame)
            }
            MeldToolId.COLLAGE -> {
                val inputs = current.stagedBatchFiles
                    .map { it.file }
                    .filter { it.isFile && MeldToolId.COLLAGE.acceptsExtension(it.extension) }
                    .take(MeldToolId.COLLAGE.maxBatchCount)
                require(inputs.isNotEmpty()) { context.getString(R.string.batch_empty_collage) }
                batchRecordedInputSize = inputs.sumOf { it.length() }
                ImageEngine.createPhotoCollage(inputs, outFile) { cur, tot ->
                    reportProgress(ProgressUnit.PHOTO, cur, tot)
                }
            }
            MeldToolId.STRIP_EXIF -> {
                val imgFile = ensureImageInput(context, inputFile)
                val inExt = imgFile.extension.lowercase()
                val targetExt = when {
                    inExt == "heic" || inExt == "heif" -> "jpg"
                    !MeldNativeBridge.isAvailable -> "png"
                    inExt == "jpg" || inExt == "jpeg" -> "jpg"
                    inExt == "webp" -> "webp"
                    else -> "png"
                }
                actualOutFile = File(outDir, "${baseName}_${tool.name.lowercase()}_${uniqueTag}.$targetExt")
                ImageEngine.stripImageExif(imgFile, actualOutFile)
            }
            MeldToolId.SCAN_QR -> {
                val payload = opts.qrPayloadText.trim().ifBlank { "meld.app" }
                ImageEngine.generateQrStudioCard(payload, outFile)
            }
            MeldToolId.PDF_TO_PNG,
            MeldToolId.PDF_TO_JPG -> {
                val pdfFile = ensurePdfInput(context, inputFile)
                val pageCount = DocumentEngine.countPdfPages(pdfFile)
                val exportAll = pageCount > 1 && opts.pdfImageAllPages
                val format = if (tool == MeldToolId.PDF_TO_JPG) "jpg" else "png"
                val safeBase = pdfFile.nameWithoutExtension.ifBlank { "pages" }
                val targetName = when {
                    exportAll -> "${safeBase}_${pageCount}pages_${tool.name.lowercase()}_${uniqueTag}.zip"
                    pageCount > 1 -> "${safeBase}_p${opts.pdfImagePage.coerceIn(1, pageCount)}_${tool.name.lowercase()}_${uniqueTag}.$format"
                    else -> outFile.name
                }
                actualOutFile = File(outDir, targetName)
                DocumentEngine.exportPdfToImages(
                    inputFile = pdfFile,
                    outputFile = actualOutFile,
                    format = format,
                    allPages = exportAll,
                    singlePage1Based = opts.pdfImagePage,
                    onProgress = { cur, tot -> reportProgress(ProgressUnit.PAGE, cur, tot) }
                ).summary
            }
            MeldToolId.PDF_TO_MD -> {
                DocumentEngine.convertPdfToMarkdown(ensurePdfInput(context, inputFile), outFile)
            }
            MeldToolId.PDF_TO_HTML -> {
                DocumentEngine.convertPdfToHtml(ensurePdfInput(context, inputFile), outFile) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
            }
            MeldToolId.PDF_TO_DOCX -> {
                DocumentEngine.convertPdfToDocx(ensurePdfInput(context, inputFile), outFile)
            }
            MeldToolId.PDF_TO_TXT -> {
                DocumentEngine.extractPdfPlainText(ensurePdfInput(context, inputFile), outFile)
            }
            MeldToolId.COMPRESS_PDF -> {
                DocumentEngine.compressPdf(ensurePdfInput(context, inputFile), outFile, opts.targetKb) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
            }
            MeldToolId.HANDOUT -> {
                DocumentEngine.buildHandoutPdf(
                    ensurePdfInput(context, inputFile),
                    outFile,
                    opts.handoutPagesPerSheet
                ) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
            }
            MeldToolId.LOCK_STAMP -> {
                val stamped = DocumentEngine.stampWatermark(ensurePdfInput(context, inputFile), outFile, opts.stampText) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
                if (opts.stampPassword.isEmpty()) {
                    stamped
                } else {
                    app.meld.android.engine.lockPdf(outFile, opts.stampPassword)
                    "$stamped and locked with your password"
                }
            }
            MeldToolId.REDACT -> {
                DocumentEngine.redactAndFlattenPdf(
                    inputFile = ensurePdfInput(context, inputFile),
                    outputFile = outFile,
                    redactionZones = opts.redactionZones,
                    targetPage1Based = opts.redactTargetPage,
                    applyToAllPages = opts.redactAllPages
                ) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
            }
            MeldToolId.PDF_ORGANIZE -> {
                val pdfFile = ensurePdfInput(context, inputFile)
                val totalPages = DocumentEngine.countPdfPages(pdfFile).coerceAtLeast(1)
                val specs = opts.organizePages.takeIf { it.isNotEmpty() }
                    ?: (1..totalPages).map { PdfOrganizePageSpec(it, 0) }
                DocumentEngine.organizePdfPages(pdfFile, specs, outFile) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
            }
            MeldToolId.SIGN_PDF -> {
                val pdfFile = ensurePdfInput(context, inputFile)
                DocumentEngine.signPdf(
                    inputFile = pdfFile,
                    outputFile = outFile,
                    strokes = opts.signatureStrokes,
                    typedName = opts.signatureTypedName,
                    placement = opts.signaturePlacement,
                    targetPage1Based = opts.signatureTargetPage,
                    applyToAllPages = opts.signatureAllPages
                ) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
            }
            MeldToolId.PDF_EXTRACT -> {
                DocumentEngine.extractPageRange(
                    ensurePdfInput(context, inputFile),
                    outFile,
                    opts.pageRangeStart,
                    opts.pageRangeEnd
                ) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
            }
            MeldToolId.PDF_MERGE -> {
                val pdfInputs = current.stagedBatchFiles
                    .map { it.file }
                    .filter { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
                    .take(MeldToolId.PDF_MERGE.maxBatchCount)
                require(pdfInputs.size >= 2) { context.getString(R.string.vm_err_merge_need_two) }
                batchRecordedInputSize = pdfInputs.sumOf { it.length() }
                DocumentEngine.mergePdfs(pdfInputs, outFile) { cur, tot ->
                    reportProgress(ProgressUnit.PDF_FILE, cur, tot)
                }
            }
            MeldToolId.STRIP_PDF_META -> {
                DocumentEngine.stripPdfMetadata(ensurePdfInput(context, inputFile), outFile) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
            }
            MeldToolId.VISUALIZE -> {
                MediaEngine.renderAudioWaveformPng(ensureAudioInput(context, inputFile), outFile)
            }
            MeldToolId.SPEED_2X -> {
                MediaEngine.speed2xAudio(ensureAudioInput(context, inputFile), outFile)
            }
            MeldToolId.SHEET_TO_PDF -> {
                DocumentEngine.convertSheetToPdf(ensureCsvInput(context, inputFile), outFile)
            }
            MeldToolId.SHEET_TO_MD -> {
                MediaEngine.convertCsvToMarkdownTable(ensureCsvInput(context, inputFile), outFile)
            }
            MeldToolId.TABLE_CONVERT -> {
                MediaEngine.convertCsvToJson(ensureCsvInput(context, inputFile), outFile)
            }
            MeldToolId.PACK_ZIP -> {
                val zipInputs = current.stagedBatchFiles
                    .filter { it.file.isFile }
                    .take(MeldToolId.PACK_ZIP.maxBatchCount)
                    .map { MediaEngine.ZipInputEntry(it.file, it.displayName) }
                require(zipInputs.isNotEmpty()) { context.getString(R.string.batch_empty_zip) }
                batchRecordedInputSize = zipInputs.sumOf { it.file.length() }
                MediaEngine.packEntriesToZip(zipInputs, outFile) { cur, tot ->
                    reportProgress(ProgressUnit.ARCHIVE_FILE, cur, tot)
                }
            }
            MeldToolId.UNZIP -> {
                val zipFile = ensureZipInput(context, inputFile)
                val entryCount = ZipFile(zipFile).use { zf ->
                    var count = 0
                    val en = zf.entries()
                    while (en.hasMoreElements()) {
                        if (!en.nextElement().isDirectory) count++
                    }
                    count
                }
                val chosenEntry = opts.selectedZipEntry ?: if (entryCount == 1) {
                    ZipFile(zipFile).use { zf ->
                        val en = zf.entries()
                        var onlyName: String? = null
                        while (en.hasMoreElements()) {
                            val entry = en.nextElement()
                            if (!entry.isDirectory) {
                                onlyName = entry.name
                                break
                            }
                        }
                        onlyName
                    }
                } else null

                if (chosenEntry != null) {
                    val leaf = chosenEntry.substringAfterLast('/').substringAfterLast('\\')
                    val entryExt = leaf.substringAfterLast('.', "").lowercase()
                    val entryBase = leaf.substringBeforeLast('.').ifBlank { baseName }
                        .replace(Regex("[^A-Za-z0-9._-]"), "_")
                        .take(40)
                    val extSuffix = if (VALID_EXT_REGEX.matches(entryExt)) ".$entryExt" else ""
                    actualOutFile = File(outDir, "${entryBase}_unzip_${uniqueTag}${extSuffix}")
                    val bytes = MediaEngine.extractSingleZipEntry(zipFile, chosenEntry, actualOutFile)
                    context.getString(R.string.vm_unzip_single, leaf, SelectedFileInfo.formatByteCount(bytes))
                } else {
                    val unpackedDir = File(outDir, "${baseName}_${tool.name.lowercase()}_${uniqueTag}_files")
                    val res = MediaEngine.extractZipSafely(zipFile, unpackedDir) { cur, tot ->
                        reportProgress(ProgressUnit.ARCHIVE_FILE, cur, tot)
                    }
                    val totalFormatted = SelectedFileInfo.formatByteCount(res.totalBytes)
                    val header = context.getString(
                        R.string.vm_unzip_manifest_header,
                        zipFile.name,
                        res.extractedFiles.size,
                        totalFormatted
                    )
                    val manifestText = buildString {
                        append(header)
                        res.entryNames.zip(res.extractedFiles).forEachIndexed { idx, (entryName, extractedFile) ->
                            append("${idx + 1}. $entryName (${SelectedFileInfo.formatByteCount(extractedFile.length())})\n")
                        }
                    }
                    actualOutFile.writeText(manifestText)
                    context.getString(R.string.vm_unzip_all, res.extractedFiles.size, totalFormatted)
                }
            }
            MeldToolId.WORD_TO_PDF -> {
                require(inputFile.isFile && inputFile.extension.equals("docx", ignoreCase = true)) {
                    "Pick a .docx file first."
                }
                app.meld.android.engine.wordToPdf(inputFile, outFile)
                "Converted the document text to PDF"
            }
            MeldToolId.PPTX_TO_PDF -> {
                val pptxFile = ensurePptxInput(context, inputFile)
                val res = PptxEngine.convertPptxToPdf(pptxFile, outFile, fontCacheDir = context.cacheDir) { cur, tot ->
                    reportProgress(ProgressUnit.SLIDE, cur, tot)
                }
                if (res.embeddedFontsUsed > 0) {
                    context.getString(
                        R.string.vm_pptx_pdf_embedded,
                        res.slideCount,
                        res.slideWidthPt.roundToInt(),
                        res.slideHeightPt.roundToInt(),
                        res.embeddedFontsUsed
                    )
                } else {
                    context.getString(
                        R.string.vm_pptx_pdf_mapped,
                        res.slideCount,
                        res.slideWidthPt.roundToInt(),
                        res.slideHeightPt.roundToInt()
                    )
                }
            }
            MeldToolId.PPTX_TO_PNG, MeldToolId.PPTX_TO_JPG -> {
                val pptxFile = ensurePptxInput(context, inputFile)
                val slideCount = PptxEngine.countSlides(pptxFile) ?: 1
                val exportAll = slideCount > 1 && opts.pptxImageAllSlides
                val fmt = if (tool == MeldToolId.PPTX_TO_JPG) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
                val formatExt = if (tool == MeldToolId.PPTX_TO_JPG) "jpg" else "png"
                val safeBase = pptxFile.nameWithoutExtension.ifBlank { "deck" }
                val targetName = when {
                    exportAll -> "${safeBase}_${slideCount}slides_${tool.name.lowercase()}_${uniqueTag}.zip"
                    slideCount > 1 -> "${safeBase}_s${opts.pptxImageSlide.coerceIn(1, slideCount)}_${tool.name.lowercase()}_${uniqueTag}.$formatExt"
                    else -> outFile.name
                }
                actualOutFile = File(outDir, targetName)
                val res = PptxEngine.renderPptxSlidesToImages(
                    inputFile = pptxFile,
                    outputFile = actualOutFile,
                    format = fmt,
                    allSlides = exportAll,
                    singleSlide1Based = opts.pptxImageSlide,
                    fontCacheDir = context.cacheDir,
                    onProgress = { cur, tot -> reportProgress(ProgressUnit.SLIDE, cur, tot) }
                )
                when {
                    res.isZipArchive -> context.getString(R.string.vm_pptx_images_zip, res.slideCount, formatExt.uppercase())
                    res.slideCount > 1 -> context.getString(R.string.vm_pptx_single_slide_rendered, res.resolvedSingleSlide, res.slideCount, formatExt.uppercase())
                    else -> context.getString(R.string.vm_pptx_image_rendered, res.slideCount, formatExt.uppercase())
                }
            }
            MeldToolId.PPTX_TO_HTML -> {
                val res = PptxEngine.convertPptxToHtml(
                    ensurePptxInput(context, inputFile),
                    outFile,
                    fontCacheDir = context.cacheDir
                ) { cur, tot ->
                    reportProgress(ProgressUnit.SLIDE, cur, tot)
                }
                context.getString(R.string.vm_pptx_html_exported, res.slideCount, res.tableCount, res.noteCount)
            }
            MeldToolId.PPTX_TO_DOCX -> {
                val res = PptxEngine.convertPptxToDocx(ensurePptxInput(context, inputFile), outFile) { cur, tot ->
                    reportProgress(ProgressUnit.SLIDE, cur, tot)
                }
                context.getString(R.string.vm_pptx_docx_exported, res.slideCount, res.tableCount, res.noteCount)
            }
            MeldToolId.PPTX_TO_MD, MeldToolId.PPTX_TO_TXT -> {
                val pptxFile = ensurePptxInput(context, inputFile)
                val res = if (tool == MeldToolId.PPTX_TO_MD) {
                    PptxEngine.convertPptxToMarkdown(pptxFile, outFile)
                } else {
                    PptxEngine.extractPptxPlainText(pptxFile, outFile)
                }
                context.getString(R.string.vm_pptx_text_extracted, res.slideCount, res.tableCount, res.noteCount)
            }
            MeldToolId.PPTX_HANDOUT -> {
                val res = PptxEngine.buildPptxHandoutPdf(
                    ensurePptxInput(context, inputFile),
                    outFile,
                    slidesPerPage = opts.handoutPagesPerSheet,
                    fontCacheDir = context.cacheDir
                ) { cur, tot ->
                    reportProgress(ProgressUnit.PAGE, cur, tot)
                }
                context.getString(R.string.vm_pptx_handout_built, opts.handoutPagesPerSheet, res.slideCount)
            }
            MeldToolId.PPTX_SANITIZE -> {
                val res = PptxEngine.sanitizePptx(ensurePptxInput(context, inputFile), outFile)
                context.getString(R.string.vm_pptx_sanitized, res.slideCount, res.preservedEntries, res.strippedNotesCount)
            }
        }

        checkActive()
        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val recordedInputSize = when {
            batchRecordedInputSize != null -> batchRecordedInputSize
            tool == MeldToolId.SCAN_QR -> opts.qrPayloadText.trim().ifBlank { "meld.app" }.length.toLong()
            else -> inputFile.length()
        }
        return ConversionResult(
            tool = tool,
            outputFile = actualOutFile,
            inputSizeBytes = recordedInputSize,
            outputSizeBytes = actualOutFile.length(),
            summary = context.getString(R.string.vm_result_summary_with_duration, summary, elapsed),
            durationMs = elapsed
        )
    }

    fun autoProvideSampleForTool(context: Context, tool: MeldToolId): File {
        val sampleDir = File(context.cacheDir, "samples").apply { mkdirs() }
        return when (tool.category) {
            MeldCategory.IMAGE_STUDIO -> SampleFileFactory.createSampleImage(sampleDir)
            MeldCategory.PDF_DOCS -> SampleFileFactory.createSamplePdf(sampleDir)
            MeldCategory.SLIDES -> SampleFileFactory.createSamplePptx(sampleDir)
            MeldCategory.AUDIO_VIDEO -> SampleFileFactory.createSampleAudioWav(sampleDir)
            MeldCategory.DATA_TABLES -> {
                when (tool) {
                    MeldToolId.PACK_ZIP -> SampleFileFactory.createSamplePdf(sampleDir)
                    MeldToolId.UNZIP -> SampleFileFactory.createSampleZip(sampleDir)
                    else -> SampleFileFactory.createSampleCsv(sampleDir)
                }
            }
            MeldCategory.ALL -> SampleFileFactory.createSampleImage(sampleDir)
        }
    }

    private fun ensureImageInput(context: Context, file: File): File {
        val ext = file.extension.lowercase()
        return if (ext in setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif") && file.isFile) {
            file
        } else {
            SampleFileFactory.createSampleImage(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensureZipInput(context: Context, file: File): File {
        return if (file.extension.lowercase() == "zip" && file.isFile) {
            file
        } else {
            SampleFileFactory.createSampleZip(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensurePdfInput(context: Context, file: File): File {
        return if (file.extension.lowercase() == "pdf" && file.isFile) {
            file
        } else {
            SampleFileFactory.createSamplePdf(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensurePptxInput(context: Context, file: File): File {
        return if (file.extension.lowercase() == "pptx" && file.isFile) {
            file
        } else {
            SampleFileFactory.createSamplePptx(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensureCsvInput(context: Context, file: File): File {
        return if (file.extension.lowercase() in setOf("csv", "tsv", "txt", "xlsx") && file.isFile) {
            file
        } else {
            SampleFileFactory.createSampleCsv(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensureAudioInput(context: Context, file: File): File {
        return if (file.extension.lowercase() in setOf("wav", "pcm", "mp3", "m4a", "aac", "ogg", "mp4") && file.isFile) {
            file
        } else {
            SampleFileFactory.createSampleAudioWav(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }
}
