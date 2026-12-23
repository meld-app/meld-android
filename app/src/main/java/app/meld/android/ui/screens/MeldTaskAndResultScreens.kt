package app.meld.android.ui.screens

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import app.meld.android.R

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meld.android.model.ConversionResult
import app.meld.android.model.MeldToolId
import app.meld.android.model.ProgressUnit
import app.meld.android.model.RedactionRect
import app.meld.android.model.SelectedFileInfo
import app.meld.android.ui.MeldAdaptiveLayout
import app.meld.android.ui.MeldUiState
import app.meld.android.ui.components.AnimatedHandoutDiagram
import app.meld.android.ui.components.BeforeAfterComparisonCard
import app.meld.android.ui.components.CollageGridAssembleStage
import app.meld.android.ui.components.CompressPlatesStage
import app.meld.android.ui.components.CompressionRatioPill
import app.meld.android.ui.components.MeldAdaptiveChipRow
import app.meld.android.ui.components.MeldOutlinedTextField
import app.meld.android.ui.components.MergeBookletStage
import app.meld.android.ui.components.PolaroidFormatMorphStage
import app.meld.android.ui.components.QrMatrixStage
import app.meld.android.ui.components.RedactSweepStage
import app.meld.android.ui.components.RemoveBgCurtainStage
import app.meld.android.ui.components.ResizeFrameStage
import app.meld.android.ui.components.ResultShowcaseCard
import app.meld.android.ui.components.SpecializedToolShowcaseCard
import app.meld.android.ui.components.SplitPageSpreadStage
import app.meld.android.ui.components.StampSlamPreview
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.components.TactilePillButton
import app.meld.android.ui.components.TactileRulerSlider
import app.meld.android.ui.components.ZipPackStage
import app.meld.android.ui.components.ZipInspectEntry
import app.meld.android.ui.components.countPdfPagesSafe
import app.meld.android.ui.components.decodePreviewBitmap
import app.meld.android.ui.components.readBoundedOutputText
import app.meld.android.ui.components.readZipInspectEntries
import app.meld.android.ui.components.renderPdfPagePreview
import app.meld.android.ui.components.renderPdfPageThumbnails
import app.meld.android.ui.components.renderPptxSlidePreview
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.MeldMotion
import app.meld.android.ui.theme.meldColors
import app.meld.android.ui.theme.meldSharedToolBounds
import app.meld.android.ui.theme.rememberReduceMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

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
    onUpdateHandoutMode: (Int) -> Unit,
    onUpdateQrPayload: (String) -> Unit,
    onUpdatePageRange: (Int, Int) -> Unit,
    onUpdatePdfImageScope: (Boolean, Int) -> Unit = { _, _ -> },
    onUpdatePptxImageScope: (Boolean, Int) -> Unit = { _, _ -> },
    onUpdateChromaTolerance: (Int) -> Unit,
    onUpdateRedactionZones: (List<RedactionRect>) -> Unit = {}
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
            file.cleanTitle,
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
                    Text(
                        text = fileSubtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = colors.textSecondary
                    )
                }
            }

            // Contextual Tactile Card per Tool (shared-bounds morph target from Home/Tools grid tile)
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
                                onUpdateStampText = onUpdateStampText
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
                                onUpdateZones = onUpdateRedactionZones
                            )
                        }

                        MeldToolId.PDF_MERGE,
                        MeldToolId.COLLAGE,
                        MeldToolId.IMG_TO_PDF,
                        MeldToolId.PACK_ZIP -> {
                            BatchQueueTaskControls(
                                tool = tool,
                                stagedFiles = batchFiles,
                                recentResults = uiState.recentResults,
                                onPickFiles = onPickBatchFiles,
                                onAddSample = onAddBatchSample,
                                onAddRecent = onAddBatchRecent,
                                onDuplicateItem = onDuplicateBatchItem,
                                onMoveItem = onMoveBatchItem,
                                onRemoveItem = onRemoveBatchItem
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
                        onClick = if (uiState.isProcessing) null else onOpenChangeFile,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.incompatible_file_notice,
                                    file.extension.uppercase()
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.change_short),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    textDecoration = TextDecoration.Underline
                                ),
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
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
        val ctaEnabled = !uiState.isProcessing &&
            (tool != MeldToolId.REDACT || options.redactionZones.isNotEmpty()) &&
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompressTaskControls(
    sourceBytes: Long,
    targetKb: Int,
    onUpdateTargetKb: (Int) -> Unit
) {
    val sourceKb = max(40, (sourceBytes / 1024.0).toInt())
    val maxSliderKb = max(30, minOf(sourceKb, 2000))
    var showCustomInput by remember { mutableStateOf(false) }
    var customText by remember(showCustomInput) { mutableStateOf(targetKb.toString()) }
    val displayKb by animateIntAsState(
        targetValue = targetKb,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "displayTargetKb"
    )
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(LocalDensity.current.fontScale)

    val colors = meldColors
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Signature Butter Yellow Card with Tick Ruler
        TactileCard(
            backgroundColor = colors.butter,
            cornerRadius = MeldDimens.CardCorner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                CompressPlatesStage(
                    sourceBytes = sourceBytes,
                    targetKb = targetKb
                )
                Spacer(modifier = Modifier.height(14.dp))
                val aimForBlock: @Composable () -> Unit = {
                    Column {
                        Text(
                            text = stringResource(R.string.aim_for_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkOnAccent.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$displayKb",
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                fontSize = 54.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkOnAccent,
                                lineHeight = 56.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.unit_kb),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.inkOnAccent,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }
                }
                if (largeFont) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        aimForBlock()
                        CompressionRatioPill(
                            ratio = targetKb.toFloat() / max(1, sourceKb).toFloat()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        aimForBlock()
                        CompressionRatioPill(
                            ratio = targetKb.toFloat() / max(1, sourceKb).toFloat()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                TactileRulerSlider(
                    value = targetKb.coerceIn(10, maxSliderKb),
                    minValue = 10,
                    maxValue = maxSliderKb,
                    valueLabel = stringResource(R.string.kb_value_format, targetKb.coerceIn(10, maxSliderKb)),
                    onValueChange = {
                        showCustomInput = false
                        onUpdateTargetKb(it)
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.kb_value_format, 10),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.inkOnAccent
                    )
                    Text(
                        text = stringResource(R.string.kb_value_format, maxSliderKb),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.inkOnAccent
                    )
                }
            }
        }

        // Now vs After Comparison Pill Bars
        BeforeAfterComparisonCard(
            nowLabel = SelectedFileInfo.formatByteCount(sourceBytes),
            afterLabel = stringResource(R.string.kb_value_format, targetKb),
            afterRatio = (targetKb.toFloat() / max(1, sourceKb).toFloat())
        )

        // Presets Row matching Reference Page 2
        val presets = listOf(25, 40, 60)
        MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
            presets.forEach { preset ->
                TactileChipPill(
                    label = stringResource(R.string.kb_value_format, preset),
                    selected = !showCustomInput && targetKb == preset,
                    onClick = {
                        showCustomInput = false
                        customText = preset.toString()
                        onUpdateTargetKb(preset)
                    }
                )
            }
            TactileChipPill(
                label = stringResource(R.string.custom_preset_label),
                selected = showCustomInput || !presets.contains(targetKb),
                onClick = {
                    showCustomInput = !showCustomInput
                    if (showCustomInput) customText = targetKb.toString()
                }
            )
        }

        AnimatedVisibility(visible = showCustomInput) {
            MeldOutlinedTextField(
                value = customText,
                onValueChange = { txt ->
                    val digitsOnly = txt.filter { it.isDigit() }.take(4)
                    customText = digitsOnly
                    digitsOnly.toIntOrNull()?.let { v ->
                        if (v >= 10) {
                            onUpdateTargetKb(v.coerceIn(10, maxSliderKb))
                        }
                    }
                },
                labelText = stringResource(R.string.custom_kb_input_label, maxSliderKb),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HandoutTaskControls(
    pagesPerSheet: Int,
    onUpdateHandoutMode: (Int) -> Unit
) {
    val colors = meldColors
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TactileCard(
            backgroundColor = colors.mint,
            cornerRadius = MeldDimens.CardCorner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = stringResource(R.string.study_layout_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkOnAccent.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (pagesPerSheet) {
                        2 -> stringResource(R.string.study_layout_2up_desc)
                        3 -> stringResource(R.string.study_layout_3up_desc)
                        else -> stringResource(R.string.study_layout_4up_desc)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inkOnAccent
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Morphing Mini Sheet Paper Visual Diagram
                AnimatedHandoutDiagram(pagesPerSheet = pagesPerSheet)
            }
        }

        MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
            listOf(
                2 to R.string.handout_2_up,
                3 to R.string.handout_3_up_long,
                4 to R.string.handout_4_up
            ).forEach { (mode, labelRes) ->
                TactileChipPill(
                    label = stringResource(labelRes),
                    selected = pagesPerSheet == mode,
                    onClick = { onUpdateHandoutMode(mode) }
                )
            }
        }
    }
}

@Composable
private fun SplitPdfTaskControls(
    totalPages: Int,
    startPage: Int,
    endPage: Int,
    onUpdateRange: (Int, Int) -> Unit,
    file: SelectedFileInfo? = null
) {
    val safeTotal = max(1, totalPages)
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(LocalDensity.current.fontScale)
    var pageThumbnails by remember { mutableStateOf<List<android.graphics.Bitmap>>(emptyList()) }
    LaunchedEffect(file?.file?.absolutePath, file?.sizeBytes) {
        pageThumbnails = withContext(Dispatchers.IO) {
            if (file != null && file.extension.equals("pdf", ignoreCase = true) && file.file.isFile) {
                renderPdfPageThumbnails(file.file, maxPages = 6, maxDim = 220)
            } else {
                emptyList()
            }
        }
    }
    DisposableEffect(pageThumbnails) {
        val current = pageThumbnails
        onDispose {
            current.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SplitPageSpreadStage(
            totalPages = safeTotal,
            startPage = startPage,
            endPage = endPage,
            pageThumbnails = pageThumbnails,
            onSelectPage = { tapped ->
                when {
                    tapped < startPage -> onUpdateRange(tapped, endPage)
                    tapped > endPage -> onUpdateRange(startPage, tapped)
                    tapped == startPage && startPage < endPage -> onUpdateRange(tapped + 1, endPage)
                    tapped == endPage && endPage > startPage -> onUpdateRange(startPage, tapped - 1)
                    else -> onUpdateRange(tapped, tapped)
                }
            }
        )

        if (largeFont) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PageStepperCard(
                    title = stringResource(R.string.from_page_label),
                    value = startPage,
                    onMinus = { onUpdateRange(max(1, startPage - 1), endPage) },
                    onPlus = { onUpdateRange(minOf(endPage, startPage + 1), endPage) },
                    modifier = Modifier.fillMaxWidth()
                )
                PageStepperCard(
                    title = stringResource(R.string.to_page_label),
                    value = endPage,
                    onMinus = { onUpdateRange(startPage, max(startPage, endPage - 1)) },
                    onPlus = { onUpdateRange(startPage, minOf(safeTotal, endPage + 1)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PageStepperCard(
                    title = stringResource(R.string.from_page_label),
                    value = startPage,
                    onMinus = { onUpdateRange(max(1, startPage - 1), endPage) },
                    onPlus = { onUpdateRange(minOf(endPage, startPage + 1), endPage) },
                    modifier = Modifier.weight(1f)
                )
                PageStepperCard(
                    title = stringResource(R.string.to_page_label),
                    value = endPage,
                    onMinus = { onUpdateRange(startPage, max(startPage, endPage - 1)) },
                    onPlus = { onUpdateRange(startPage, minOf(safeTotal, endPage + 1)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PageStepperCard(
    title: String,
    value: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = meldColors
    TactileCard(
        backgroundColor = colors.surface,
        cornerRadius = 20.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TactileCircleIconButton(
                    icon = Icons.Default.Remove,
                    contentDescription = stringResource(R.string.cd_decrease),
                    onClick = onMinus,
                    size = 34.dp
                )
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.textPrimary
                )
                TactileCircleIconButton(
                    icon = Icons.Default.Add,
                    contentDescription = stringResource(R.string.cd_increase),
                    onClick = onPlus,
                    size = 34.dp
                )
            }
        }
    }
}

@Composable
private fun StampTaskControls(
    stampText: String,
    onUpdateStampText: (String) -> Unit
) {
    val colors = meldColors
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StampSlamPreview(stampText = stampText)

        MeldOutlinedTextField(
            value = stampText,
            onValueChange = onUpdateStampText,
            labelText = stringResource(R.string.watermark_input_label),
            modifier = Modifier.fillMaxWidth()
        )

        MeldAdaptiveChipRow {
            listOf(
                R.string.watermark_preset_confidential,
                R.string.watermark_preset_verified,
                R.string.watermark_preset_draft,
                R.string.watermark_preset_internal
            ).forEach { presetRes ->
                val preset = stringResource(presetRes)
                TactileChipPill(
                    label = preset,
                    selected = stampText == preset,
                    onClick = { onUpdateStampText(preset) }
                )
            }
        }
    }
}

@Composable
private fun ResizeTaskControls(
    percent: Int,
    addFrame: Boolean,
    onUpdatePercent: (Int) -> Unit,
    onToggleFrame: (Boolean) -> Unit
) {
    val colors = meldColors
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TactileCard(
            backgroundColor = colors.butter,
            cornerRadius = MeldDimens.CardCorner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                ResizeFrameStage(percent = percent, addFrame = addFrame)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.scale_output_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkOnAccent.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.percent_value, percent),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.inkOnAccent
                )
                Spacer(modifier = Modifier.height(10.dp))
                TactileRulerSlider(
                    value = percent.coerceIn(25, 200),
                    minValue = 25,
                    maxValue = 200,
                    valueLabel = stringResource(R.string.percent_value, percent.coerceIn(25, 200)),
                    onValueChange = onUpdatePercent
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.percent_value, 25),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.inkOnAccent
                    )
                    Text(
                        text = stringResource(R.string.percent_value, 200),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.inkOnAccent
                    )
                }
            }
        }

        TactileCard(
            backgroundColor = colors.surface,
            cornerRadius = 20.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = addFrame,
                        role = Role.Switch,
                        onValueChange = onToggleFrame
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.add_studio_border_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.add_studio_border_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                Switch(
                    checked = addFrame,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.inkOnAccent,
                        checkedTrackColor = colors.coral,
                        checkedBorderColor = colors.border,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.warmSurface,
                        uncheckedBorderColor = colors.border
                    )
                )
            }
        }
    }
}

@Composable
private fun RemoveBgTaskControls(
    tolerance: Int,
    onUpdateTolerance: (Int) -> Unit
) {
    val removeColors = meldColors
    TactileCard(
        backgroundColor = removeColors.butter,
        cornerRadius = MeldDimens.CardCorner,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            RemoveBgCurtainStage(tolerance = tolerance)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.edge_feathering_label),
                style = MaterialTheme.typography.labelSmall,
                color = removeColors.inkOnAccent.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$tolerance",
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 52.sp,
                fontWeight = FontWeight.ExtraBold,
                color = removeColors.inkOnAccent
            )
            Text(
                text = stringResource(R.string.edge_feathering_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = removeColors.inkOnAccent.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            TactileRulerSlider(
                value = tolerance.coerceIn(15, 95),
                minValue = 15,
                maxValue = 95,
                valueLabel = "${tolerance.coerceIn(15, 95)}",
                onValueChange = onUpdateTolerance
            )
        }
    }
}

@Composable
private fun QrTaskControls(
    payload: String,
    onUpdatePayload: (String) -> Unit
) {
    val colors = meldColors
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        QrMatrixStage(payload = payload)

        MeldOutlinedTextField(
            value = payload,
            onValueChange = onUpdatePayload,
            labelText = stringResource(R.string.qr_payload_label),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private data class RedactionPreset(
    val rect: RedactionRect,
    @StringRes val labelRes: Int
)

private fun RedactionRect.matchesBounds(other: RedactionRect): Boolean =
    left == other.left && top == other.top && right == other.right && bottom == other.bottom

@Composable
private fun RedactTaskControls(
    file: SelectedFileInfo?,
    selectedZones: List<RedactionRect>,
    onUpdateZones: (List<RedactionRect>) -> Unit
) {
    val presetZones = remember {
        listOf(
            RedactionPreset(RedactionRect(0.08f, 0.08f, 0.92f, 0.17f), R.string.redact_zone_header_id),
            RedactionPreset(RedactionRect(0.10f, 0.24f, 0.90f, 0.34f), R.string.redact_zone_upper_strip),
            RedactionPreset(RedactionRect(0.10f, 0.42f, 0.90f, 0.56f), R.string.redact_zone_mid_block),
            RedactionPreset(RedactionRect(0.10f, 0.76f, 0.90f, 0.88f), R.string.redact_zone_footer_sig),
            RedactionPreset(RedactionRect(0.04f, 0.04f, 0.96f, 0.96f), R.string.redact_zone_full_page)
        )
    }

    var pdfPreview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(file?.file?.absolutePath, file?.sizeBytes) {
        pdfPreview = withContext(Dispatchers.IO) {
            if (file != null && file.extension.equals("pdf", ignoreCase = true) && file.file.isFile) {
                renderPdfPagePreview(file.file, maxDim = 640)
            } else null
        }
    }

    DisposableEffect(pdfPreview) {
        val bmp = pdfPreview
        onDispose {
            if (bmp != null && !bmp.isRecycled) bmp.recycle()
        }
    }

    val colors = meldColors
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RedactSweepStage()

        if (pdfPreview != null) {
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = MeldDimens.CardCorner,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.redaction_targets_header, selectedZones.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(595f / 842f)
                            .background(colors.paperFill)
                    ) {
                        pdfPreview?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_redact_preview),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            for (zone in selectedZones) {
                                val l = size.width * zone.left
                                val t = size.height * zone.top
                                val w = size.width * (zone.right - zone.left)
                                val h = size.height * (zone.bottom - zone.top)
                                drawRect(
                                    color = colors.inkOnAccent.copy(alpha = 0.88f),
                                    topLeft = Offset(l, t),
                                    size = Size(w, h)
                                )
                                drawRect(
                                    color = colors.coral,
                                    topLeft = Offset(l, t),
                                    size = Size(w, h),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
            presetZones.forEach { preset ->
                val isSelected = selectedZones.any { it.matchesBounds(preset.rect) }
                TactileChipPill(
                    label = stringResource(preset.labelRes),
                    selected = isSelected,
                    onClick = {
                        val updated = if (isSelected) {
                            selectedZones.filterNot { it.matchesBounds(preset.rect) }
                        } else {
                            selectedZones + preset.rect
                        }
                        onUpdateZones(updated)
                    }
                )
            }
        }
    }
}

@Composable
private fun batchSummaryForCollage(count: Int): String = when {
    count <= 0 -> stringResource(R.string.batch_empty_collage)
    count == 1 -> stringResource(R.string.batch_summary_collage_single)
    count == 2 -> stringResource(R.string.batch_summary_collage_multi, count, "2×1")
    count <= 4 -> stringResource(R.string.batch_summary_collage_multi, count, "2×2")
    count <= 6 -> stringResource(R.string.batch_summary_collage_multi, count, "3×2")
    else -> stringResource(R.string.batch_summary_collage_multi, minOf(count, 9), "3×3")
}

@Composable
private fun BatchQueueTaskControls(
    tool: MeldToolId,
    stagedFiles: List<SelectedFileInfo>,
    recentResults: List<ConversionResult>,
    onPickFiles: () -> Unit,
    onAddSample: () -> Unit,
    onAddRecent: (ConversionResult) -> Unit,
    onDuplicateItem: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit
) {
    val colors = meldColors
    val cardColor = when (tool) {
        MeldToolId.PDF_MERGE -> colors.periwinkle
        MeldToolId.COLLAGE -> colors.butter
        MeldToolId.IMG_TO_PDF -> colors.mint
        else -> colors.lavender
    }
    val headerRes = when (tool) {
        MeldToolId.PDF_MERGE -> R.string.batch_queue_header_merge
        MeldToolId.COLLAGE -> R.string.batch_queue_header_collage
        MeldToolId.IMG_TO_PDF -> R.string.batch_queue_header_img_pdf
        else -> R.string.batch_queue_header_zip
    }
    val pickLabelRes = when (tool) {
        MeldToolId.PDF_MERGE -> R.string.batch_pick_pdfs
        MeldToolId.COLLAGE, MeldToolId.IMG_TO_PDF -> R.string.batch_pick_photos
        else -> R.string.batch_pick_files
    }
    val statusLine = when (tool) {
        MeldToolId.PDF_MERGE -> when {
            stagedFiles.isEmpty() -> stringResource(R.string.batch_empty_merge)
            stagedFiles.size == 1 -> stringResource(R.string.batch_need_one_more_pdf)
            else -> stringResource(
                R.string.batch_summary_merge,
                stagedFiles.size,
                stagedFiles.sumOf { it.pageCount ?: 1 }
            )
        }
        MeldToolId.COLLAGE -> batchSummaryForCollage(stagedFiles.size)
        MeldToolId.IMG_TO_PDF -> when {
            stagedFiles.isEmpty() -> stringResource(R.string.batch_empty_img_pdf)
            stagedFiles.size == 1 -> stringResource(R.string.batch_summary_img_pdf_single)
            else -> stringResource(R.string.batch_summary_img_pdf_multi, stagedFiles.size)
        }
        else -> if (stagedFiles.isEmpty()) {
            stringResource(R.string.batch_empty_zip)
        } else {
            stringResource(
                R.string.batch_summary_zip,
                stagedFiles.size,
                SelectedFileInfo.formatByteCount(stagedFiles.sumOf { it.sizeBytes })
            )
        }
    }

    val stagedPaths = remember(stagedFiles) { stagedFiles.map { it.file.absolutePath }.toSet() }
    val compatibleRecent = remember(recentResults, stagedPaths, tool) {
        recentResults
            .filter { conv ->
                conv.outputFile.isFile &&
                    conv.outputFile.absolutePath !in stagedPaths &&
                    when (tool) {
                        MeldToolId.PDF_MERGE -> conv.outputFile.extension.equals("pdf", ignoreCase = true)
                        MeldToolId.COLLAGE, MeldToolId.IMG_TO_PDF -> tool.acceptsExtension(conv.outputFile.extension)
                        MeldToolId.PACK_ZIP -> true
                        else -> false
                    }
            }
            .distinctBy { it.outputFile.absolutePath }
            .take(2)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TactileCard(
            backgroundColor = cardColor,
            cornerRadius = MeldDimens.CardCorner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tool) {
                    MeldToolId.PDF_MERGE, MeldToolId.IMG_TO_PDF -> MergeBookletStage()
                    MeldToolId.COLLAGE -> CollageGridAssembleStage()
                    else -> ZipPackStage()
                }

                Text(
                    text = stringResource(headerRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkOnAccent.copy(alpha = 0.85f)
                )

                Text(
                    text = statusLine,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkOnAccent
                )

                MeldAdaptiveChipRow(horizontalSpacing = 8.dp) {
                    TactilePillButton(
                        text = stringResource(pickLabelRes),
                        icon = Icons.Default.FolderOpen,
                        backgroundColor = colors.inkOnAccent,
                        contentColor = colors.paperFill,
                        onClick = onPickFiles,
                        height = 42.dp
                    )
                    TactileChipPill(
                        label = stringResource(R.string.batch_add_sample),
                        selected = false,
                        onClick = onAddSample
                    )
                    compatibleRecent.forEach { conv ->
                        val shortName = conv.outputFile.nameWithoutExtension.take(14)
                        TactileChipPill(
                            label = stringResource(R.string.batch_add_recent_prefix, shortName),
                            selected = false,
                            onClick = { onAddRecent(conv) }
                        )
                    }
                }
            }
        }

        stagedFiles.forEachIndexed { index, item ->
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.defaultMinSize(minWidth = 28.dp, minHeight = 28.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = colors.chipSelectedBg,
                            border = BorderStroke(1.5.dp, colors.border)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.chipSelectedContent
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.cleanTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.localizedMetaLine(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.warmSurface,
                            border = BorderStroke(1.5.dp, colors.border)
                        ) {
                            Text(
                                text = item.extension.uppercase().ifBlank { stringResource(R.string.stage_badge_file) },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TactileCircleIconButton(
                            icon = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.cd_duplicate_item),
                            onClick = { onDuplicateItem(index) },
                            enabled = stagedFiles.size < tool.maxBatchCount,
                            size = 34.dp
                        )
                        TactileCircleIconButton(
                            icon = Icons.Default.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.cd_move_up),
                            onClick = { onMoveItem(index, -1) },
                            enabled = index > 0,
                            size = 34.dp
                        )
                        TactileCircleIconButton(
                            icon = Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_move_down),
                            onClick = { onMoveItem(index, 1) },
                            enabled = index < stagedFiles.lastIndex,
                            size = 34.dp
                        )
                        TactileCircleIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_remove_item),
                            onClick = { onRemoveItem(index) },
                            size = 34.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PagedImageExportTaskControls(
    tool: MeldToolId,
    totalUnits: Int,
    exportAll: Boolean,
    selectedUnit: Int,
    onUpdateScope: (Boolean, Int) -> Unit
) {
    val colors = meldColors
    val safeTotal = totalUnits.coerceAtLeast(1)
    val clampedUnit = selectedUnit.coerceIn(1, safeTotal)
    val isSlides = tool == MeldToolId.PPTX_TO_PNG || tool == MeldToolId.PPTX_TO_JPG
    val formatUpper = if (tool == MeldToolId.PDF_TO_JPG || tool == MeldToolId.PPTX_TO_JPG) "JPG" else "PNG"
    val sourceExt = if (isSlides) "PPTX" else "PDF"
    val cardBg = when (tool) {
        MeldToolId.PDF_TO_JPG, MeldToolId.PPTX_TO_JPG -> colors.peach
        MeldToolId.PPTX_TO_PNG -> colors.butter
        else -> colors.lavender
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TactileCard(
            backgroundColor = cardBg,
            cornerRadius = MeldDimens.CardCorner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PolaroidFormatMorphStage(
                    sourceExt = sourceExt,
                    targetExt = formatUpper
                )

                Text(
                    text = stringResource(
                        if (isSlides) R.string.pptx_img_scope_label else R.string.pdf_img_scope_label
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkOnAccent.copy(alpha = 0.85f)
                )

                Text(
                    text = when {
                        safeTotal == 1 -> stringResource(
                            if (isSlides) R.string.pptx_img_single_deck_note else R.string.pdf_img_single_doc_note,
                            formatUpper
                        )
                        exportAll -> stringResource(
                            if (isSlides) R.string.pptx_img_summary_all else R.string.pdf_img_summary_all,
                            safeTotal,
                            formatUpper
                        )
                        else -> stringResource(
                            if (isSlides) R.string.pptx_img_summary_single else R.string.pdf_img_summary_single,
                            clampedUnit,
                            safeTotal,
                            formatUpper
                        )
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.inkOnAccent
                )

                if (safeTotal > 1) {
                    MeldAdaptiveChipRow(horizontalSpacing = 8.dp) {
                        TactileChipPill(
                            label = stringResource(
                                if (isSlides) R.string.pptx_img_all_slides_zip else R.string.pdf_img_all_pages_zip
                            ),
                            selected = exportAll,
                            onClick = { onUpdateScope(true, clampedUnit) }
                        )
                        TactileChipPill(
                            label = stringResource(
                                if (isSlides) R.string.pptx_img_single_slide else R.string.pdf_img_single_page
                            ),
                            selected = !exportAll,
                            onClick = { onUpdateScope(false, clampedUnit) }
                        )
                    }
                }
            }
        }

        if (safeTotal > 1 && !exportAll) {
            PageStepperCard(
                title = stringResource(
                    if (isSlides) R.string.pptx_img_slide_label else R.string.pdf_img_page_label,
                    safeTotal
                ),
                value = clampedUnit,
                onMinus = { onUpdateScope(false, max(1, clampedUnit - 1)) },
                onPlus = { onUpdateScope(false, minOf(safeTotal, clampedUnit + 1)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GenericConversionTaskCard(
    tool: MeldToolId,
    file: SelectedFileInfo?
) {
    SpecializedToolShowcaseCard(tool = tool, file = file)
}

@Composable
private fun InfoStatusBanner(message: String) {
    val colors = meldColors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MeldDimens.SubCardCorner),
        color = colors.mint,
        border = BorderStroke(2.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.size(26.dp),
                shape = CircleShape,
                color = colors.inkOnAccent
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = colors.paperFill,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkOnAccent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ErrorShakeBanner(
    message: String,
    onDismiss: (() -> Unit)? = null
) {
    val colors = meldColors
    val reduceMotion = rememberReduceMotion()
    val density = LocalDensity.current
    val shakeOffset = remember(message) { Animatable(0f) }
    val badgePop = remember(message) { Animatable(if (reduceMotion) 1f else 0.90f) }

    LaunchedEffect(message, reduceMotion) {
        if (reduceMotion) {
            shakeOffset.snapTo(0f)
            badgePop.snapTo(1f)
            return@LaunchedEffect
        }
        badgePop.animateTo(1f, tween(durationMillis = MeldMotion.UI_MS, easing = MeldMotion.EaseOvershoot))
        val peaks = listOf(-7f, 7f, -5f, 5f, -3f, 0f)
        for (p in peaks) {
            shakeOffset.animateTo(p, tween(durationMillis = 40, easing = MeldMotion.EaseOut))
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Assertive }
            .graphicsLayer {
                translationX = with(density) { shakeOffset.value.dp.toPx() }
            },
        shape = RoundedCornerShape(MeldDimens.SubCardCorner),
        color = colors.errorSurface,
        border = BorderStroke(2.dp, colors.errorBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer {
                        scaleX = badgePop.value
                        scaleY = badgePop.value
                    },
                shape = CircleShape,
                color = colors.error
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onError
                    )
                }
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                TactileCircleIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_dismiss),
                    onClick = onDismiss,
                    backgroundColor = colors.surface,
                    size = 30.dp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MeldResultScreen(
    result: ConversionResult,
    bannerMessage: String?,
    isBannerError: Boolean = false,
    onClose: () -> Unit,
    onDismissBanner: () -> Unit = {},
    onContinueTool: (MeldToolId) -> Unit,
    onSaveToDownloads: (File) -> Unit,
    onOpenExternal: (File) -> Unit = {},
    onRenameResult: (String) -> Unit = {},
    onShowBanner: (String, Boolean) -> Unit = { _, _ -> },
    onShare: (File) -> Unit
) {
    val colors = meldColors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(LocalDensity.current.fontScale)
    val ext = result.outputFile.extension.lowercase()
    val isTextCopyable = ext in setOf("md", "txt", "json", "html")
    val isInspectable = isTextCopyable ||
        ext in setOf("zip", "pdf", "pptx", "png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif")
    val followUps = remember(result.tool, result.outputFile) {
        result.tool.followUpTools(ext)
    }

    var showInspectorSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(result.outputFile.absolutePath) {
        mutableStateOf(result.outputFile.nameWithoutExtension)
    }

    val copyTextToClipboard: () -> Unit = {
        coroutineScope.launch {
            val text = withContext(Dispatchers.IO) {
                readBoundedOutputText(result.outputFile, maxChars = 262_144).first
            }
            val cm = context.getSystemService(ClipboardManager::class.java)
            cm?.setPrimaryClip(ClipData.newPlainText(result.outputFile.name, text))
            onShowBanner(context.getString(R.string.vm_copied_output_text), false)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header: Circular X + Result
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TactileCircleIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        onClick = onClose,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = stringResource(R.string.result_heading),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                }
            }

            // Soft Lavender Showcase Card (tappable to open Full Output Inspector)
            item {
                ResultShowcaseCard(
                    result = result,
                    onInspect = if (isInspectable) {
                        { showInspectorSheet = true }
                    } else null,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Celebratory Editorial Headline + Summary
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(result.tool.resultHeadlineRes),
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = result.summary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = colors.textSecondary
                    )
                }
            }

            // Crisp White Output Filename Strip + Inline Rename
            item {
                TactileCard(
                    backgroundColor = colors.surface,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = result.outputFile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = if (largeFont) 3 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = SelectedFileInfo.formatByteCount(result.outputSizeBytes),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                        }
                        TactileCircleIconButton(
                            icon = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.cd_rename_file),
                            onClick = {
                                renameDraft = result.outputFile.nameWithoutExtension
                                showRenameDialog = true
                            },
                            backgroundColor = colors.warmSurface,
                            size = 36.dp
                        )
                    }
                }
            }

            // Quick Output Utility Chips: Inspect + 1-Tap Copy Text
            if (isInspectable || isTextCopyable) {
                item {
                    MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
                        if (isInspectable) {
                            TactilePillButton(
                                text = stringResource(R.string.action_inspect),
                                icon = Icons.Default.Visibility,
                                backgroundColor = colors.butter,
                                contentColor = colors.inkOnAccent,
                                onClick = { showInspectorSheet = true },
                                height = 42.dp
                            )
                        }
                        if (isTextCopyable) {
                            TactilePillButton(
                                text = stringResource(R.string.action_copy_text),
                                icon = Icons.Default.ContentCopy,
                                backgroundColor = colors.mint,
                                contentColor = colors.inkOnAccent,
                                onClick = copyTextToClipboard,
                                height = 42.dp
                            )
                        }
                    }
                }
            }

            // Keep Going Chaining Pills
            if (followUps.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.keep_going_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textSecondary
                        )
                        MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
                            followUps.forEach { nextTool ->
                                TactileChipPill(
                                    label = stringResource(nextTool.titleRes),
                                    selected = false,
                                    onClick = { onContinueTool(nextTool) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pinned Confirmation / Error Banner directly above action bar (always visible without scrolling)
        if (bannerMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvas)
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                if (isBannerError) {
                    ErrorShakeBanner(
                        message = bannerMessage,
                        onDismiss = onDismissBanner
                    )
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.mint,
                        border = BorderStroke(MeldDimens.StrokeWidth, colors.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = bannerMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkOnAccent,
                                modifier = Modifier.weight(1f)
                            )
                            TactileCircleIconButton(
                                icon = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_dismiss),
                                onClick = onDismissBanner,
                                backgroundColor = colors.surface,
                                size = 28.dp
                            )
                        }
                    }
                }
            }
        }

        // Fixed Bottom Tactile Action Bar: Save (Coral) + Open + Share
        val bottomModifier = Modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .padding(horizontal = 20.dp, vertical = 14.dp)
        if (largeFont) {
            Column(
                modifier = bottomModifier,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactilePillButton(
                    text = stringResource(R.string.action_save),
                    icon = Icons.Default.Download,
                    backgroundColor = colors.coral,
                    onClick = { onSaveToDownloads(result.outputFile) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactilePillButton(
                        text = stringResource(R.string.action_open),
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        backgroundColor = colors.surface,
                        contentColor = colors.textPrimary,
                        onClick = { onOpenExternal(result.outputFile) },
                        modifier = Modifier.weight(1f)
                    )
                    TactilePillButton(
                        text = stringResource(R.string.action_share),
                        icon = Icons.Default.IosShare,
                        backgroundColor = colors.surface,
                        contentColor = colors.textPrimary,
                        onClick = { onShare(result.outputFile) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Row(
                modifier = bottomModifier,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactilePillButton(
                    text = stringResource(R.string.action_save),
                    icon = Icons.Default.Download,
                    backgroundColor = colors.coral,
                    onClick = { onSaveToDownloads(result.outputFile) },
                    modifier = Modifier.weight(1.15f)
                )
                TactilePillButton(
                    text = stringResource(R.string.action_open),
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    backgroundColor = colors.surface,
                    contentColor = colors.textPrimary,
                    onClick = { onOpenExternal(result.outputFile) },
                    modifier = Modifier.weight(1f)
                )
                TactilePillButton(
                    text = stringResource(R.string.action_share),
                    icon = Icons.Default.IosShare,
                    backgroundColor = colors.surface,
                    contentColor = colors.textPrimary,
                    onClick = { onShare(result.outputFile) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = colors.canvas,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.rename_dialog_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                MeldOutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    labelText = stringResource(R.string.rename_dialog_label, ext.ifBlank { "file" }),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRenameDialog = false
                        onRenameResult(renameDraft)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.rename_dialog_confirm),
                        fontWeight = FontWeight.Bold,
                        color = colors.coral
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colors.textSecondary
                    )
                }
            }
        )
    }

    if (showInspectorSheet) {
        ResultOutputInspectorSheet(
            result = result,
            onDismiss = { showInspectorSheet = false },
            onCopyText = copyTextToClipboard
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResultOutputInspectorSheet(
    result: ConversionResult,
    onDismiss: () -> Unit,
    onCopyText: () -> Unit
) {
    val colors = meldColors
    val file = result.outputFile
    val ext = file.extension.lowercase()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val titleRes = when {
        ext in setOf("md", "txt", "json", "html") -> R.string.inspector_title_text
        ext == "zip" -> R.string.inspector_title_zip
        ext == "pdf" -> R.string.inspector_title_pdf
        ext == "pptx" -> R.string.inspector_title_pptx
        else -> R.string.inspector_title_image
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(titleRes, ext.uppercase()),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                TactileCircleIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    onClick = onDismiss,
                    size = 38.dp
                )
            }

            when {
                ext in setOf("md", "txt", "json", "html") -> {
                    var loadedText by remember(file.absolutePath) { mutableStateOf("") }
                    var wasTruncated by remember(file.absolutePath) { mutableStateOf(false) }
                    LaunchedEffect(file.absolutePath, result.outputSizeBytes) {
                        val (txt, trunc) = withContext(Dispatchers.IO) {
                            readBoundedOutputText(file, maxChars = 65536)
                        }
                        loadedText = txt
                        wasTruncated = trunc
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TactilePillButton(
                            text = stringResource(R.string.action_copy_text),
                            icon = Icons.Default.ContentCopy,
                            backgroundColor = colors.mint,
                            contentColor = colors.inkOnAccent,
                            onClick = onCopyText,
                            height = 40.dp
                        )
                    }
                    if (wasTruncated) {
                        Text(
                            text = stringResource(R.string.inspector_truncated_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = loadedText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp)
                            )
                        }
                    }
                }

                ext == "zip" -> {
                    var entries by remember(file.absolutePath) {
                        mutableStateOf<List<ZipInspectEntry>>(emptyList())
                    }
                    LaunchedEffect(file.absolutePath, result.outputSizeBytes) {
                        entries = withContext(Dispatchers.IO) {
                            readZipInspectEntries(file)
                        }
                    }
                    val totalUncompressed = entries.sumOf { it.sizeBytes }
                    Text(
                        text = stringResource(
                            R.string.inspector_zip_summary,
                            entries.size,
                            SelectedFileInfo.formatByteCount(totalUncompressed)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(entries.size, key = { idx -> "${idx}_${entries[idx].name}" }) { idx ->
                            val entry = entries[idx]
                            TactileCard(
                                backgroundColor = colors.surface,
                                cornerRadius = 14.dp,
                                elevationOffset = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                                    )
                                    Text(
                                        text = SelectedFileInfo.formatByteCount(entry.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                ext == "pdf" || ext == "pptx" -> {
                    var currentIndex by remember(file.absolutePath) { mutableIntStateOf(0) }
                    var totalUnits by remember(file.absolutePath) { mutableIntStateOf(1) }
                    var pageBmp by remember(file.absolutePath) { mutableStateOf<android.graphics.Bitmap?>(null) }

                    LaunchedEffect(file.absolutePath, currentIndex, result.outputSizeBytes) {
                        val (bmp, total) = withContext(Dispatchers.IO) {
                            if (ext == "pdf") {
                                val count = countPdfPagesSafe(file).coerceAtLeast(1)
                                renderPdfPagePreview(file, maxDim = 1280, pageIndex0Based = currentIndex) to count
                            } else {
                                renderPptxSlidePreview(file, slideIndex0Based = currentIndex, maxDim = 1280)
                            }
                        }
                        totalUnits = total.coerceAtLeast(1)
                        pageBmp = bmp
                    }

                    DisposableEffect(pageBmp) {
                        val bmp = pageBmp
                        onDispose {
                            if (bmp != null && !bmp.isRecycled) bmp.recycle()
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TactileCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_prev_page),
                            enabled = currentIndex > 0,
                            onClick = { if (currentIndex > 0) currentIndex-- },
                            size = 42.dp
                        )
                        Text(
                            text = stringResource(
                                if (ext == "pdf") R.string.inspector_page_counter else R.string.inspector_slide_counter,
                                currentIndex + 1,
                                totalUnits
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textPrimary
                        )
                        TactileCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_page),
                            enabled = currentIndex + 1 < totalUnits,
                            onClick = { if (currentIndex + 1 < totalUnits) currentIndex++ },
                            size = 42.dp
                        )
                    }

                    TactileCard(
                        backgroundColor = colors.paperFill,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = pageBmp
                            if (bmp != null && !bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_result_preview),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CircularProgressIndicator(color = colors.coral)
                            }
                        }
                    }
                }

                else -> {
                    var imgBmp by remember(file.absolutePath) { mutableStateOf<android.graphics.Bitmap?>(null) }
                    LaunchedEffect(file.absolutePath, result.outputSizeBytes) {
                        imgBmp = withContext(Dispatchers.IO) {
                            decodePreviewBitmap(file, maxDim = 1440)
                        }
                    }
                    DisposableEffect(imgBmp) {
                        val bmp = imgBmp
                        onDispose {
                            if (bmp != null && !bmp.isRecycled) bmp.recycle()
                        }
                    }
                    imgBmp?.takeIf { !it.isRecycled }?.let { bmp ->
                        Text(
                            text = "${bmp.width}×${bmp.height} px · ${SelectedFileInfo.formatByteCount(result.outputSizeBytes)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary
                        )
                    }
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = imgBmp
                            if (bmp != null && !bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_result_preview),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CircularProgressIndicator(color = colors.coral)
                            }
                        }
                    }
                }
            }
        }
    }
}
