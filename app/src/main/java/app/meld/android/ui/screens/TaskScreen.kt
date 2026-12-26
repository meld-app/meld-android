package app.meld.android.ui.screens

import androidx.compose.ui.res.stringResource
import app.meld.android.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meld.android.model.ConversionResult
import app.meld.android.model.MeldToolId
import app.meld.android.model.PdfOrganizePageSpec
import app.meld.android.model.ProgressUnit
import app.meld.android.model.RedactionRect
import app.meld.android.model.SelectedFileInfo
import app.meld.android.model.SignaturePlacement
import app.meld.android.model.SignatureStroke
import app.meld.android.model.bidiIsolate
import app.meld.android.model.middleEllipsize
import app.meld.android.ui.MeldUiState
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.components.TactilePillButton
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.MeldMotion
import app.meld.android.ui.theme.meldColors
import app.meld.android.ui.theme.meldSharedToolBounds
import java.io.File
import kotlin.math.max
import app.meld.android.ui.screens.tasks.CompressTaskControls
import app.meld.android.ui.screens.tasks.HandoutTaskControls
import app.meld.android.ui.screens.tasks.SplitPdfTaskControls
import app.meld.android.ui.screens.tasks.StampTaskControls
import app.meld.android.ui.screens.tasks.ResizeTaskControls
import app.meld.android.ui.screens.tasks.RemoveBgTaskControls
import app.meld.android.ui.screens.tasks.QrTaskControls
import app.meld.android.ui.screens.tasks.PdfOrganizeTaskControls
import app.meld.android.ui.screens.tasks.RedactTaskControls
import app.meld.android.ui.screens.tasks.SanitizeMetadataTaskControls
import app.meld.android.ui.screens.tasks.SignPdfTaskControls
import app.meld.android.ui.screens.tasks.UnzipTaskControls
import app.meld.android.ui.screens.tasks.BatchQueueHeaderCard
import app.meld.android.ui.screens.tasks.batchQueueItems
import app.meld.android.ui.screens.tasks.batchSummaryForCollage
import app.meld.android.ui.screens.tasks.PagedImageExportTaskControls
import app.meld.android.ui.screens.tasks.GenericConversionTaskCard
import app.meld.android.ui.screens.tasks.InfoStatusBanner
import app.meld.android.ui.screens.tasks.ErrorShakeBanner

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeldTaskScreen(
    tool: MeldToolId,
    uiState: MeldUiState,
    onBack: () -> Unit,
    onRunTool: () -> Unit,
    onCancelProcessing: () -> Unit = {},
    onDismissBanner: () -> Unit = {},
    onOpenChangeFile: () -> Unit = {},
    onPickBatchFiles: () -> Unit = {},
    onAddBatchSample: () -> Unit = {},
    onAddBatchRecent: (ConversionResult) -> Unit = {},
    onDuplicateBatchItem: (Int) -> Unit = {},
    onMoveBatchItem: (Int, Int) -> Unit = { _, _ -> },
    onRemoveBatchItem: (Int) -> Unit = {},
    onUpdateTargetKb: (Int) -> Unit,
    onUpdateResizePercent: (Int) -> Unit,
    onToggleStudioFrame: (Boolean) -> Unit,
    onUpdateStampText: (String) -> Unit,
    onUpdateStampPassword: (String) -> Unit = {},
    onUpdateHandoutMode: (Int) -> Unit,
    onUpdateQrPayload: (String) -> Unit,
    onUpdatePageRange: (Int, Int) -> Unit,
    onUpdatePdfImageScope: (Boolean, Int) -> Unit = { _, _ -> },
    onUpdatePptxImageScope: (Boolean, Int) -> Unit = { _, _ -> },
    onUpdateChromaTolerance: (Int) -> Unit,
    onUpdateSelectedZipEntry: (String?) -> Unit = {},
    onUpdateOrganizePages: (List<PdfOrganizePageSpec>) -> Unit = {},
    onUpdateSignature: (List<SignatureStroke>, String, Int, Boolean, SignaturePlacement) -> Unit = { _, _, _, _, _ -> },
    onUpdateRedactScope: (Int, Boolean) -> Unit = { _, _ -> },
    onUpdateRedactionZones: (List<RedactionRect>) -> Unit = {},
    onUseSampleForTool: () -> Unit = {}
) {
    val colors = meldColors
    val file = uiState.selectedFile
    val options = uiState.options
    val batchFiles = uiState.stagedBatchFiles
    val usesSampleFallback = !tool.supportsBatchQueue &&
        file != null &&
        tool != MeldToolId.SCAN_QR &&
        !tool.acceptsExtension(file.extension)
    val fileSubtitle = when {
        tool == MeldToolId.PDF_MERGE -> {
            if (batchFiles.isEmpty()) stringResource(R.string.batch_empty_merge)
            else {
                val pagesTotal = batchFiles.sumOf { it.pageCount ?: 1 }
                if (batchFiles.size == 1) {
                    stringResource(R.string.batch_summary_merge_single, pagesTotal)
                } else {
                    stringResource(R.string.batch_summary_merge, batchFiles.size, pagesTotal)
                }
            }
        }
        tool == MeldToolId.COLLAGE -> batchSummaryForCollage(batchFiles.size)
        tool == MeldToolId.IMG_TO_PDF -> when {
            batchFiles.isEmpty() -> stringResource(R.string.batch_empty_img_pdf)
            batchFiles.size == 1 -> stringResource(R.string.batch_summary_img_pdf_single)
            else -> stringResource(R.string.batch_summary_img_pdf_multi, batchFiles.size)
        }
        tool == MeldToolId.PACK_ZIP -> {
            if (batchFiles.isEmpty()) stringResource(R.string.batch_empty_zip)
            else {
                val totalSize = SelectedFileInfo.formatByteCount(batchFiles.sumOf { it.sizeBytes })
                stringResource(R.string.batch_summary_zip, batchFiles.size, totalSize)
            }
        }
        tool == MeldToolId.SCAN_QR -> stringResource(R.string.qr_task_subtitle)
        file != null -> stringResource(
            R.string.file_info_inline,
            file.cleanTitle.middleEllipsize(36).bidiIsolate(),
            file.localizedMetaLine()
        )
        else -> stringResource(R.string.built_in_sample_ready)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Scrollable Task Content
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header: Circular < + Tool Title + Friendly Subtitle
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TactileCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onBack,
                            size = 44.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = stringResource(tool.titleRes),
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = fileSubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = colors.textSecondary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        if (uiState.isSelectedFileSample && file != null) {
                            SampleFileBadge(modifier = Modifier.align(Alignment.CenterVertically))
                        }
                    }
                }
            }

            // Contextual Tactile Card per Tool (shared-bounds morph target from Home/Tools grid tile)
            if (tool.supportsBatchQueue) {
                item {
                    Box(modifier = Modifier.meldSharedToolBounds("tool-${tool.name}")) {
                        BatchQueueHeaderCard(
                            tool = tool,
                            stagedFiles = batchFiles,
                            recentResults = uiState.recentResults,
                            onPickFiles = onPickBatchFiles,
                            onAddSample = onAddBatchSample,
                            onAddRecent = onAddBatchRecent
                        )
                    }
                }
                batchQueueItems(
                    tool = tool,
                    stagedFiles = batchFiles,
                    onDuplicateItem = onDuplicateBatchItem,
                    onMoveItem = onMoveBatchItem,
                    onRemoveItem = onRemoveBatchItem
                )
            } else {
                item {
                    Box(modifier = Modifier.meldSharedToolBounds("tool-${tool.name}")) {
                        when (tool) {
                            MeldToolId.COMPRESS, MeldToolId.COMPRESS_PDF -> {
                                CompressTaskControls(
                                    sourceBytes = file?.sizeBytes ?: (72L * 1024L),
                                    targetKb = options.targetKb,
                                    onUpdateTargetKb = onUpdateTargetKb
                                )
                            }

                            MeldToolId.HANDOUT, MeldToolId.PPTX_HANDOUT -> {
                                HandoutTaskControls(
                                    pagesPerSheet = options.handoutPagesPerSheet,
                                    onUpdateHandoutMode = onUpdateHandoutMode
                                )
                            }

                            MeldToolId.PDF_EXTRACT -> {
                                SplitPdfTaskControls(
                                    file = file,
                                    totalPages = file?.pageCount ?: 4,
                                    startPage = options.pageRangeStart,
                                    endPage = options.pageRangeEnd,
                                    onUpdateRange = onUpdatePageRange
                                )
                            }

                            MeldToolId.PDF_TO_PNG,
                            MeldToolId.PDF_TO_JPG -> {
                                val pdfPages = if (file != null && tool.acceptsExtension(file.extension)) {
                                    (file.pageCount ?: 1).coerceAtLeast(1)
                                } else {
                                    4
                                }
                                PagedImageExportTaskControls(
                                    tool = tool,
                                    totalUnits = pdfPages,
                                    exportAll = options.pdfImageAllPages,
                                    selectedUnit = options.pdfImagePage,
                                    onUpdateScope = onUpdatePdfImageScope
                                )
                            }

                            MeldToolId.PPTX_TO_PNG,
                            MeldToolId.PPTX_TO_JPG -> {
                                val slideTotal = if (file != null && tool.acceptsExtension(file.extension)) {
                                    (file.slideCount ?: 1).coerceAtLeast(1)
                                } else {
                                    3
                                }
                                PagedImageExportTaskControls(
                                    tool = tool,
                                    totalUnits = slideTotal,
                                    exportAll = options.pptxImageAllSlides,
                                    selectedUnit = options.pptxImageSlide,
                                    onUpdateScope = onUpdatePptxImageScope
                                )
                            }

                            MeldToolId.LOCK_STAMP -> {
                                StampTaskControls(
                                    stampText = options.stampText,
                                    onUpdateStampText = onUpdateStampText,
                                    password = options.stampPassword,
                                    onUpdatePassword = onUpdateStampPassword
                                )
                            }

                            MeldToolId.RESIZE_IMAGE -> {
                                ResizeTaskControls(
                                    percent = options.resizePercent,
                                    addFrame = options.addStudioFrame,
                                    onUpdatePercent = onUpdateResizePercent,
                                    onToggleFrame = onToggleStudioFrame
                                )
                            }

                            MeldToolId.REMOVE_BG -> {
                                RemoveBgTaskControls(
                                    tolerance = options.chromaTolerance,
                                    onUpdateTolerance = onUpdateChromaTolerance
                                )
                            }

                            MeldToolId.SCAN_QR -> {
                                QrTaskControls(
                                    payload = options.qrPayloadText,
                                    onUpdatePayload = onUpdateQrPayload
                                )
                            }

                            MeldToolId.REDACT -> {
                                RedactTaskControls(
                                    file = file,
                                    selectedZones = options.redactionZones,
                                    targetPage = options.redactTargetPage,
                                    allPages = options.redactAllPages,
                                    onUpdateTargetPage = { p -> onUpdateRedactScope(p, options.redactAllPages) },
                                    onToggleAllPages = { all -> onUpdateRedactScope(options.redactTargetPage, all) },
                                    onUpdateZones = onUpdateRedactionZones
                                )
                            }

                            MeldToolId.PDF_ORGANIZE -> {
                                PdfOrganizeTaskControls(
                                    file = file,
                                    pages = options.organizePages,
                                    onUpdatePages = onUpdateOrganizePages
                                )
                            }

                            MeldToolId.SIGN_PDF -> {
                                SignPdfTaskControls(
                                    file = file,
                                    strokes = options.signatureStrokes,
                                    typedName = options.signatureTypedName,
                                    targetPage = options.signatureTargetPage,
                                    allPages = options.signatureAllPages,
                                    placement = options.signaturePlacement,
                                    onUpdateSignature = onUpdateSignature
                                )
                            }

                            MeldToolId.UNZIP -> {
                                UnzipTaskControls(
                                    file = file,
                                    selectedEntry = options.selectedZipEntry,
                                    onSelectEntry = onUpdateSelectedZipEntry
                                )
                            }

                            MeldToolId.STRIP_EXIF,
                            MeldToolId.STRIP_PDF_META,
                            MeldToolId.PPTX_SANITIZE -> {
                                SanitizeMetadataTaskControls(
                                    tool = tool,
                                    file = file
                                )
                            }

                            else -> {
                                GenericConversionTaskCard(
                                    tool = tool,
                                    file = file
                                )
                            }
                        }
                    }
                }
            }

            uiState.bannerMessage?.let { msg ->
                item {
                    if (uiState.isBannerError) {
                        ErrorShakeBanner(
                            message = msg,
                            onDismiss = onDismissBanner
                        )
                    } else {
                        InfoStatusBanner(message = msg)
                    }
                }
            }

            if (usesSampleFallback) {
                item {
                    TactileCard(
                        backgroundColor = colors.warmSurface,
                        cornerRadius = MeldDimens.SubCardCorner,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.incompatible_file_notice,
                                    file.extension.uppercase()
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NoticeActionPill(
                                    label = stringResource(R.string.action_choose_file),
                                    backgroundColor = colors.coral,
                                    contentColor = colors.inkOnAccent,
                                    enabled = !uiState.isProcessing,
                                    onClick = onOpenChangeFile
                                )
                                NoticeActionPill(
                                    label = stringResource(R.string.action_use_sample_file),
                                    backgroundColor = colors.surface,
                                    contentColor = colors.textPrimary,
                                    enabled = !uiState.isProcessing,
                                    onClick = onUseSampleForTool
                                )
                            }
                        }
                    }
                }
            }

            // Privacy Guarantee Line
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.privacy_banner_task),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Fixed Bottom Tactile Coral Action Button with Hard Shadow & Press Bounce
        val isPdfImageTool = tool == MeldToolId.PDF_TO_PNG || tool == MeldToolId.PDF_TO_JPG
        val isPptxImageTool = tool == MeldToolId.PPTX_TO_PNG || tool == MeldToolId.PPTX_TO_JPG
        val effectivePdfPages = if (isPdfImageTool && file != null && tool.acceptsExtension(file.extension)) {
            (file.pageCount ?: 1).coerceAtLeast(1)
        } else {
            4
        }
        val effectivePptxSlides = if (isPptxImageTool && file != null && tool.acceptsExtension(file.extension)) {
            (file.slideCount ?: 1).coerceAtLeast(1)
        } else {
            3
        }
        val formatUpper = if (tool == MeldToolId.PDF_TO_JPG || tool == MeldToolId.PPTX_TO_JPG) "JPG" else "PNG"
        var unzipFileCount by remember(tool, file?.file?.absolutePath) { mutableIntStateOf(0) }
        LaunchedEffect(tool, file?.file?.absolutePath) {
            unzipFileCount = if (
                tool == MeldToolId.UNZIP &&
                file?.file?.isFile == true &&
                file.extension.equals("zip", ignoreCase = true)
            ) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    app.meld.android.ui.components.readZipInspectEntries(file.file).count { !it.isDirectory }
                }
            } else {
                0
            }
        }
        val ctaLabel = when {
            tool == MeldToolId.PDF_MERGE && batchFiles.size >= 2 ->
                stringResource(R.string.batch_cta_merge_n, batchFiles.size)
            tool == MeldToolId.PDF_MERGE ->
                stringResource(R.string.batch_cta_merge_need_two)
            tool == MeldToolId.COLLAGE && batchFiles.size > 1 ->
                stringResource(R.string.batch_cta_collage_n, minOf(batchFiles.size, tool.maxBatchCount))
            tool == MeldToolId.IMG_TO_PDF && batchFiles.size > 1 ->
                stringResource(R.string.batch_cta_img_to_pdf_n, minOf(batchFiles.size, tool.maxBatchCount))
            tool == MeldToolId.PACK_ZIP && batchFiles.size > 1 ->
                stringResource(R.string.batch_cta_zip_n, batchFiles.size)
            tool == MeldToolId.UNZIP && options.selectedZipEntry != null ->
                stringResource(
                    R.string.unzip_cta_single,
                    options.selectedZipEntry.substringAfterLast('/')
                )
            tool == MeldToolId.UNZIP && unzipFileCount > 1 ->
                stringResource(R.string.unzip_cta_all, unzipFileCount)
            tool == MeldToolId.PDF_ORGANIZE -> {
                val keptCount = options.organizePages.takeIf { it.isNotEmpty() }?.size
                    ?: (file?.pageCount ?: 4).coerceAtLeast(1)
                stringResource(R.string.organize_cta_pages, keptCount)
            }
            isPdfImageTool && effectivePdfPages > 1 -> {
                if (options.pdfImageAllPages) {
                    stringResource(R.string.pdf_img_cta_all, effectivePdfPages, formatUpper)
                } else {
                    stringResource(R.string.pdf_img_cta_single, options.pdfImagePage.coerceIn(1, effectivePdfPages), formatUpper)
                }
            }
            isPptxImageTool && effectivePptxSlides > 1 -> {
                if (options.pptxImageAllSlides) {
                    stringResource(R.string.pptx_img_cta_all, effectivePptxSlides, formatUpper)
                } else {
                    stringResource(R.string.pptx_img_cta_single, options.pptxImageSlide.coerceIn(1, effectivePptxSlides), formatUpper)
                }
            }
            else -> stringResource(tool.ctaLabelRes)
        }
        val hasSignatureInput = options.signatureStrokes.any { it.points.isNotEmpty() } ||
            options.signatureTypedName.isNotBlank()
        val ctaEnabled = !uiState.isProcessing &&
            !usesSampleFallback &&
            (!tool.supportsBatchQueue || batchFiles.isNotEmpty()) &&
            (tool != MeldToolId.REDACT || options.redactionZones.isNotEmpty()) &&
            (tool != MeldToolId.SIGN_PDF || hasSignatureInput) &&
            (tool != MeldToolId.PDF_MERGE || batchFiles.size >= 2)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.canvas)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            if (uiState.isProcessing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val progress = uiState.processingProgress
                    val statusText = when {
                        progress == null || progress.total <= 1 -> stringResource(R.string.working_on_it)
                        progress.unit == ProgressUnit.SLIDE ->
                            stringResource(R.string.working_progress_slides, progress.current, progress.total)
                        progress.unit == ProgressUnit.PHOTO ->
                            stringResource(R.string.working_progress_photos, progress.current, progress.total)
                        progress.unit == ProgressUnit.PDF_FILE ->
                            stringResource(R.string.working_progress_pdfs, progress.current, progress.total)
                        progress.unit == ProgressUnit.ARCHIVE_FILE ->
                            stringResource(R.string.working_progress_files, progress.current, progress.total)
                        else ->
                            stringResource(R.string.working_progress_pages, progress.current, progress.total)
                    }
                    val animatedFraction by animateFloatAsState(
                        targetValue = progress?.fraction ?: 0f,
                        animationSpec = tween(durationMillis = 160, easing = MeldMotion.EaseOut),
                        label = "taskProgressBar"
                    )
                    TactilePillButton(
                        text = "",
                        backgroundColor = colors.warmSurface,
                        contentColor = colors.textSecondary,
                        enabled = false,
                        onClick = {},
                        height = 56.dp,
                        modifier = Modifier.weight(1f),
                        customContent = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.2.dp,
                                        color = colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                }
                                if (progress != null && progress.total > 1) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.72f)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(1.5.dp))
                                            .background(colors.textPrimary.copy(alpha = 0.22f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedFraction)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(1.5.dp))
                                                .background(colors.textPrimary)
                                        )
                                    }
                                }
                            }
                        }
                    )
                    TactileCircleIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        onClick = onCancelProcessing,
                        backgroundColor = colors.surface,
                        size = 52.dp
                    )
                }
            } else {
                TactilePillButton(
                    text = ctaLabel,
                    icon = iconForTool(tool),
                    backgroundColor = if (ctaEnabled) colors.coral else colors.warmSurface,
                    contentColor = if (ctaEnabled) colors.inkOnAccent else colors.textSecondary,
                    enabled = ctaEnabled,
                    onClick = onRunTool,
                    height = 56.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun NoticeActionPill(
    label: String,
    backgroundColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = meldColors
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = backgroundColor,
            border = BorderStroke(1.5.dp, colors.border)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }
    }
}

