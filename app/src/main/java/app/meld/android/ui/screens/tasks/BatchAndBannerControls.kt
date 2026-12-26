package app.meld.android.ui.screens.tasks

import androidx.compose.ui.res.stringResource
import app.meld.android.R
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meld.android.model.ConversionResult
import app.meld.android.model.MeldToolId
import app.meld.android.model.SelectedFileInfo
import app.meld.android.model.bidiIsolate
import app.meld.android.model.middleEllipsize
import app.meld.android.ui.components.CollageGridAssembleStage
import app.meld.android.ui.components.MeldAdaptiveChipRow
import app.meld.android.ui.components.MergeBookletStage
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.components.TactilePillButton
import app.meld.android.ui.components.ZipPackStage
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.MeldMotion
import app.meld.android.ui.theme.meldColors
import app.meld.android.ui.theme.rememberReduceMotion
import java.io.File
import kotlin.math.max

@Composable
internal fun batchSummaryForCollage(count: Int): String = when {
    count <= 0 -> stringResource(R.string.batch_empty_collage)
    count == 1 -> stringResource(R.string.batch_summary_collage_single)
    count == 2 -> stringResource(R.string.batch_summary_collage_multi, count, "2×1")
    count <= 4 -> stringResource(R.string.batch_summary_collage_multi, count, "2×2")
    count <= 6 -> stringResource(R.string.batch_summary_collage_multi, count, "3×2")
    else -> stringResource(R.string.batch_summary_collage_multi, minOf(count, 9), "3×3")
}

@Composable
internal fun BatchQueueHeaderCard(
    tool: MeldToolId,
    stagedFiles: List<SelectedFileInfo>,
    recentResults: List<ConversionResult>,
    onPickFiles: () -> Unit,
    onAddSample: () -> Unit,
    onAddRecent: (ConversionResult) -> Unit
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
                    height = 48.dp,
                    fillWidth = false
                )
                TactileChipPill(
                    label = stringResource(R.string.batch_add_sample),
                    selected = false,
                    onClick = onAddSample
                )
                compatibleRecent.forEach { conv ->
                    val ext = conv.outputFile.extension.lowercase()
                    val shortBase = conv.outputFile.nameWithoutExtension.middleEllipsize(14)
                    val shortName = if (ext.isNotEmpty()) "$shortBase.$ext" else shortBase
                    TactileChipPill(
                        label = stringResource(R.string.batch_add_recent_prefix, shortName.bidiIsolate()),
                        selected = false,
                        onClick = { onAddRecent(conv) }
                    )
                }
            }
        }
    }
}

internal fun LazyListScope.batchQueueItems(
    tool: MeldToolId,
    stagedFiles: List<SelectedFileInfo>,
    onDuplicateItem: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit
) {
    itemsIndexed(
        items = stagedFiles,
        key = { index, item -> "$index:${item.file.absolutePath}" }
    ) { index, item ->
        BatchQueueItemRow(
            index = index,
            item = item,
            totalCount = stagedFiles.size,
            maxBatchCount = tool.maxBatchCount,
            onDuplicate = { onDuplicateItem(index) },
            onMoveUp = { onMoveItem(index, -1) },
            onMoveDown = { onMoveItem(index, 1) },
            onRemove = { onRemoveItem(index) }
        )
    }
}

@Composable
internal fun BatchQueueItemRow(
    index: Int,
    item: SelectedFileInfo,
    totalCount: Int,
    maxBatchCount: Int,
    onDuplicate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = meldColors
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
                            color = colors.chipSelectedContent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.cleanTitle.middleEllipsize(32).bidiIsolate(),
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
                    onClick = onDuplicate,
                    enabled = totalCount < maxBatchCount,
                    size = 34.dp
                )
                TactileCircleIconButton(
                    icon = Icons.Default.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.cd_move_up),
                    onClick = onMoveUp,
                    enabled = index > 0,
                    size = 34.dp
                )
                TactileCircleIconButton(
                    icon = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.cd_move_down),
                    onClick = onMoveDown,
                    enabled = index < totalCount - 1,
                    size = 34.dp
                )
                TactileCircleIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_remove_item),
                    onClick = onRemove,
                    size = 34.dp
                )
            }
        }
    }
}


@Composable
internal fun InfoStatusBanner(message: String) {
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
internal fun ErrorShakeBanner(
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

