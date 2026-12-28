package app.meld.android.ui.screens.tasks

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import app.meld.android.R
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meld.android.model.MeldToolId
import app.meld.android.model.RedactionRect
import app.meld.android.model.SelectedFileInfo
import app.meld.android.ui.components.MeldAdaptiveChipRow
import app.meld.android.ui.components.MeldOutlinedTextField
import app.meld.android.ui.components.QrMatrixStage
import app.meld.android.ui.components.RedactSweepStage
import app.meld.android.ui.components.RemoveBgCurtainStage
import app.meld.android.ui.components.ResizeFrameStage
import app.meld.android.ui.components.SpecializedToolShowcaseCard
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.components.TactileRulerSlider
import app.meld.android.ui.components.UnzipStage
import app.meld.android.ui.components.ZipInspectEntry
import app.meld.android.ui.components.readZipInspectEntries
import app.meld.android.ui.components.renderPdfPagePreview
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.meldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

@Composable
internal fun ResizeTaskControls(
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
internal fun RemoveBgTaskControls(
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
internal fun QrTaskControls(
    payload: String,
    onUpdatePayload: (String) -> Unit
) {
    val colors = meldColors
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        QrMatrixStage(payload = payload)

        MeldOutlinedTextField(
            value = payload,
            onValueChange = { onUpdatePayload(it.take(1024)) },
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
internal fun RedactTaskControls(
    file: SelectedFileInfo?,
    selectedZones: List<RedactionRect>,
    targetPage: Int = 1,
    allPages: Boolean = true,
    onUpdateTargetPage: (Int) -> Unit = {},
    onToggleAllPages: (Boolean) -> Unit = {},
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

    val totalPages = (file?.pageCount ?: 4).coerceAtLeast(1)
    val clampedPage = targetPage.coerceIn(1, totalPages)

    var pdfPreview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(file?.file?.absolutePath, file?.sizeBytes, clampedPage) {
        pdfPreview = withContext(Dispatchers.IO) {
            if (file != null && file.extension.equals("pdf", ignoreCase = true) && file.file.isFile) {
                renderPdfPagePreview(file.file, maxDim = 640, pageIndex0Based = clampedPage - 1)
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

        if (totalPages > 1) {
            MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
                TactileChipPill(
                    label = stringResource(R.string.redact_scope_all_pages, totalPages),
                    selected = allPages,
                    onClick = { onToggleAllPages(true) }
                )
                TactileChipPill(
                    label = stringResource(R.string.redact_scope_single_page, clampedPage),
                    selected = !allPages,
                    onClick = { onToggleAllPages(false) }
                )
            }
            PageStepperCard(
                title = stringResource(
                    if (allPages) R.string.redact_preview_page_stepper_label else R.string.redact_page_stepper_label,
                    totalPages
                ),
                value = clampedPage,
                onMinus = { onUpdateTargetPage(max(1, clampedPage - 1)) },
                onPlus = { onUpdateTargetPage(minOf(totalPages, clampedPage + 1)) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        val latestZones by rememberUpdatedState(selectedZones)
        var draftStart by remember { mutableStateOf<Offset?>(null) }
        var draftEnd by remember { mutableStateOf<Offset?>(null) }

        pdfPreview?.let { bmp ->
            val previewAspect = (bmp.width.toFloat() / max(1f, bmp.height.toFloat())).coerceIn(0.45f, 2.2f)
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = MeldDimens.CardCorner,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.redaction_targets_header, selectedZones.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = stringResource(R.string.redact_drag_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(previewAspect)
                            .background(colors.paperFill)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_redact_preview),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        val w = max(1f, size.width.toFloat())
                                        val h = max(1f, size.height.toFloat())
                                        val start = Offset(
                                            (down.position.x / w).coerceIn(0f, 1f),
                                            (down.position.y / h).coerceIn(0f, 1f)
                                        )
                                        draftStart = start
                                        draftEnd = start
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pointer = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                                ?: break
                                            pointer.consume()
                                            if (!pointer.pressed) break
                                            draftEnd = Offset(
                                                (pointer.position.x / w).coerceIn(0f, 1f),
                                                (pointer.position.y / h).coerceIn(0f, 1f)
                                            )
                                        }
                                        val s = draftStart
                                        val e = draftEnd
                                        draftStart = null
                                        draftEnd = null
                                        if (s != null && e != null) {
                                            val l = minOf(s.x, e.x)
                                            val t = minOf(s.y, e.y)
                                            val r = maxOf(s.x, e.x)
                                            val b = maxOf(s.y, e.y)
                                            if (r - l >= 0.03f && b - t >= 0.03f) {
                                                onUpdateZones(latestZones + RedactionRect(l, t, r, b, label = "custom"))
                                            }
                                        }
                                    }
                                }
                        ) {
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
                            val ds = draftStart
                            val de = draftEnd
                            if (ds != null && de != null) {
                                val l = size.width * minOf(ds.x, de.x)
                                val t = size.height * minOf(ds.y, de.y)
                                val w = size.width * kotlin.math.abs(de.x - ds.x)
                                val h = size.height * kotlin.math.abs(de.y - ds.y)
                                drawRect(
                                    color = colors.coral.copy(alpha = 0.30f),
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
                    if (selectedZones.isNotEmpty()) {
                        MeldAdaptiveChipRow(horizontalSpacing = 8.dp) {
                            TactileChipPill(
                                label = stringResource(R.string.redact_undo_box),
                                selected = false,
                                onClick = { onUpdateZones(selectedZones.dropLast(1)) }
                            )
                            TactileChipPill(
                                label = stringResource(R.string.redact_clear_boxes),
                                selected = false,
                                onClick = { onUpdateZones(emptyList()) }
                            )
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
internal fun UnzipTaskControls(
    file: SelectedFileInfo?,
    selectedEntry: String?,
    onSelectEntry: (String?) -> Unit
) {
    val colors = meldColors
    val zipFile = file?.file?.takeIf { it.isFile && it.extension.equals("zip", ignoreCase = true) }
    var entries by remember(zipFile?.absolutePath) {
        mutableStateOf<List<ZipInspectEntry>>(emptyList())
    }
    LaunchedEffect(zipFile?.absolutePath) {
        entries = if (zipFile != null) {
            withContext(Dispatchers.IO) {
                readZipInspectEntries(zipFile).filterNot { it.isDirectory }
            }
        } else {
            emptyList()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TactileCard(
            backgroundColor = colors.lavender,
            cornerRadius = MeldDimens.CardCorner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                UnzipStage()
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.unzip_scope_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkOnAccent
                )
            }
        }

        if (zipFile != null && entries.isEmpty()) {
            Text(
                text = stringResource(R.string.unzip_entries_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        } else if (entries.isNotEmpty()) {
            MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
                TactileChipPill(
                    label = stringResource(R.string.unzip_scope_all, entries.size),
                    selected = selectedEntry == null,
                    onClick = { onSelectEntry(null) }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.take(40).forEach { entry ->
                    val isSelected = selectedEntry == entry.name
                    val leaf = entry.name.substringAfterLast('/')
                    TactileCard(
                        backgroundColor = if (isSelected) colors.lavender else colors.surface,
                        cornerRadius = 14.dp,
                        elevationOffset = 1.dp,
                        onClick = { onSelectEntry(if (isSelected) null else entry.name) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = leaf,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) colors.inkOnAccent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (leaf != entry.name) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) colors.inkOnAccent.copy(alpha = 0.78f) else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = SelectedFileInfo.formatByteCount(entry.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = if (isSelected) colors.inkOnAccent else colors.textSecondary
                                )
                                if (isSelected) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.inkOnAccent
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = colors.lavender,
                                            modifier = Modifier.padding(3.dp).size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SanitizeMetadataTaskControls(
    tool: MeldToolId,
    file: SelectedFileInfo?
) {
    val colors = meldColors
    var detectedTags by remember(tool, file?.file?.absolutePath, file?.sizeBytes) {
        mutableStateOf<List<Pair<String, String>>>(emptyList())
    }
    LaunchedEffect(tool, file?.file?.absolutePath, file?.sizeBytes) {
        val target = file?.file
        detectedTags = if (target != null && target.isFile && tool.acceptsExtension(file.extension)) {
            withContext(Dispatchers.IO) {
                when (tool) {
                    MeldToolId.STRIP_EXIF -> app.meld.android.engine.ImageEngine.inspectImageMetadata(target)
                    MeldToolId.STRIP_PDF_META -> app.meld.android.engine.DocumentEngine.inspectPdfMetadata(target)
                    MeldToolId.PPTX_SANITIZE -> app.meld.android.engine.PptxEngine.inspectPptxMetadata(target)
                    else -> emptyList()
                }
            }
        } else {
            emptyList()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SpecializedToolShowcaseCard(tool = tool, file = file)

        TactileCard(
            backgroundColor = colors.surface,
            cornerRadius = MeldDimens.CardCorner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.metadata_preview_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                if (detectedTags.isEmpty()) {
                    Text(
                        text = stringResource(R.string.metadata_preview_clean),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary
                    )
                } else {
                    detectedTags.forEach { (key, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = key,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GenericConversionTaskCard(
    tool: MeldToolId,
    file: SelectedFileInfo?
) {
    SpecializedToolShowcaseCard(tool = tool, file = file)
}

