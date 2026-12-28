package app.meld.android.ui.screens.tasks

import androidx.compose.ui.res.stringResource
import app.meld.android.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meld.android.model.MeldToolId
import app.meld.android.model.SelectedFileInfo
import app.meld.android.model.formatGroupedInt
import app.meld.android.ui.MeldAdaptiveLayout
import app.meld.android.ui.components.AnimatedHandoutDiagram
import app.meld.android.ui.components.BeforeAfterComparisonCard
import app.meld.android.ui.components.CompressPlatesStage
import app.meld.android.ui.components.CompressionRatioPill
import app.meld.android.ui.components.MeldAdaptiveChipRow
import app.meld.android.ui.components.MeldOutlinedTextField
import app.meld.android.ui.components.PolaroidFormatMorphStage
import app.meld.android.ui.components.SplitPageSpreadStage
import app.meld.android.ui.components.StampSlamPreview
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.components.TactileRulerSlider
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.meldColors
import java.io.File
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompressTaskControls(
    sourceBytes: Long,
    targetKb: Int,
    onUpdateTargetKb: (Int) -> Unit
) {
    val sourceKb = max(40, (sourceBytes / 1024.0).toInt())
    val maxSliderKb = max(120, minOf(sourceKb, 4096))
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

        // Adaptive presets: compact KB targets for small files, portal limits for large PDFs/photos
        val presets = remember(sourceKb) {
            if (sourceKb <= 150) {
                listOf(25, 40, 60)
            } else {
                listOf(100, 200, 500, 1024, 2048)
                    .filter { it < sourceKb }
                    .take(4)
                    .ifEmpty { listOf(25, 40, 60) }
            }
        }
        MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
            presets.forEach { preset ->
                val chipLabel = when (preset) {
                    1024 -> stringResource(R.string.mb_value_format, 1)
                    2048 -> stringResource(R.string.mb_value_format, 2)
                    else -> stringResource(R.string.kb_value_format, preset)
                }
                TactileChipPill(
                    label = chipLabel,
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
internal fun HandoutTaskControls(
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
internal fun SplitPdfTaskControls(
    totalPages: Int,
    startPage: Int,
    endPage: Int,
    onUpdateRange: (Int, Int) -> Unit,
    file: SelectedFileInfo? = null
) {
    val safeTotal = max(1, totalPages)
    val fontScale = LocalDensity.current.fontScale
    val pdfFile = if (file != null && file.extension.equals("pdf", ignoreCase = true) && file.file.isFile) {
        file.file
    } else {
        null
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SplitPageSpreadStage(
            totalPages = safeTotal,
            startPage = startPage,
            endPage = endPage,
            pdfFile = pdfFile,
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

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackSteppers = MeldAdaptiveLayout.isNarrowOrLargeFont(maxWidth.value, fontScale)
            if (stackSteppers) {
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
}

@Composable
internal fun PageStepperCard(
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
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
                    text = formatGroupedInt(value),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false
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
internal fun StampTaskControls(
    stampText: String,
    onUpdateStampText: (String) -> Unit,
    password: String,
    onUpdatePassword: (String) -> Unit
) {
    val colors = meldColors
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StampSlamPreview(stampText = stampText)

        MeldOutlinedTextField(
            value = stampText,
            onValueChange = { onUpdateStampText(it.take(48)) },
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

        MeldOutlinedTextField(
            value = password,
            onValueChange = { onUpdatePassword(it.take(32)) },
            labelText = stringResource(R.string.stamp_password_label),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
    }
}


@Composable
internal fun PagedImageExportTaskControls(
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

