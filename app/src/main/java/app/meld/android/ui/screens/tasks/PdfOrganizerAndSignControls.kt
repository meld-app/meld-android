package app.meld.android.ui.screens.tasks

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meld.android.R
import app.meld.android.model.PdfOrganizePageSpec
import app.meld.android.model.SelectedFileInfo
import app.meld.android.model.SignaturePlacement
import app.meld.android.model.SignaturePoint
import app.meld.android.model.SignatureStroke
import app.meld.android.ui.components.MeldAdaptiveChipRow
import app.meld.android.ui.components.MeldOutlinedTextField
import app.meld.android.ui.components.PdfOrganizeStage
import app.meld.android.ui.components.SignPdfStage
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.components.renderPdfPagePreview
import app.meld.android.ui.components.renderPdfPageThumbAt
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.meldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PdfOrganizeTaskControls(
    file: SelectedFileInfo?,
    pages: List<PdfOrganizePageSpec>,
    onUpdatePages: (List<PdfOrganizePageSpec>) -> Unit
) {
    val colors = meldColors
    val pdfFile = file?.file?.takeIf { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
    val totalPages = (file?.pageCount ?: 4).coerceAtLeast(1)
    val effectivePages = remember(pages, totalPages) {
        if (pages.isNotEmpty()) pages else (1..totalPages).map { PdfOrganizePageSpec(it, 0) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TactileCard(
            backgroundColor = colors.coral,
            cornerRadius = MeldDimens.CardCorner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PdfOrganizeStage()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.organize_pages_header,
                            effectivePages.size,
                            totalPages
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkOnAccent
                    )
                    TactileChipPill(
                        label = stringResource(R.string.organize_reset),
                        selected = false,
                        onClick = {
                            onUpdatePages((1..totalPages).map { PdfOrganizePageSpec(it, 0) })
                        }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            effectivePages.forEachIndexed { idx, spec ->
                var thumb by remember(pdfFile?.absolutePath, spec.originalPage1Based) {
                    mutableStateOf<Bitmap?>(null)
                }
                LaunchedEffect(pdfFile?.absolutePath, spec.originalPage1Based) {
                    thumb = if (pdfFile != null) {
                        renderPdfPageThumbAt(pdfFile, spec.originalPage1Based - 1, maxDim = 180)
                    } else null
                }
                DisposableEffect(thumb) {
                    val bmp = thumb
                    onDispose {
                        if (bmp != null && !bmp.isRecycled) bmp.recycle()
                    }
                }
                TactileCard(
                    backgroundColor = colors.surface,
                    cornerRadius = 16.dp,
                    elevationOffset = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 52.dp, height = 68.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.paperFill),
                            contentAlignment = Alignment.Center
                        ) {
                            val activeThumb = thumb
                            if (activeThumb != null && !activeThumb.isRecycled) {
                                Image(
                                    bitmap = activeThumb.asImageBitmap(),
                                    contentDescription = stringResource(R.string.organize_page_badge, spec.originalPage1Based),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationZ = spec.rotationDeg.toFloat() }
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.organize_page_badge, spec.originalPage1Based),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.organize_page_badge, spec.originalPage1Based),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.textPrimary
                                )
                                if (spec.rotationDeg != 0) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = colors.butter,
                                        border = BorderStroke(1.dp, colors.inkOnAccent)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.organize_rotate_angle, spec.rotationDeg),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkOnAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TactileCircleIconButton(
                                    icon = Icons.Default.KeyboardArrowUp,
                                    contentDescription = stringResource(R.string.cd_move_up),
                                    enabled = idx > 0,
                                    size = 36.dp,
                                    onClick = {
                                        if (idx > 0) {
                                            val next = effectivePages.toMutableList()
                                            val item = next.removeAt(idx)
                                            next.add(idx - 1, item)
                                            onUpdatePages(next)
                                        }
                                    }
                                )
                                TactileCircleIconButton(
                                    icon = Icons.Default.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.cd_move_down),
                                    enabled = idx < effectivePages.lastIndex,
                                    size = 36.dp,
                                    onClick = {
                                        if (idx < effectivePages.lastIndex) {
                                            val next = effectivePages.toMutableList()
                                            val item = next.removeAt(idx)
                                            next.add(idx + 1, item)
                                            onUpdatePages(next)
                                        }
                                    }
                                )
                                TactileCircleIconButton(
                                    icon = Icons.AutoMirrored.Filled.RotateLeft,
                                    contentDescription = stringResource(R.string.cd_rotate_page_left),
                                    size = 36.dp,
                                    onClick = {
                                        val next = effectivePages.toMutableList()
                                        val updatedRot = (spec.rotationDeg + 270) % 360
                                        next[idx] = spec.copy(rotationDeg = updatedRot)
                                        onUpdatePages(next)
                                    }
                                )
                                TactileCircleIconButton(
                                    icon = Icons.AutoMirrored.Filled.RotateRight,
                                    contentDescription = stringResource(R.string.cd_rotate_page),
                                    size = 36.dp,
                                    onClick = {
                                        val next = effectivePages.toMutableList()
                                        val updatedRot = (spec.rotationDeg + 90) % 360
                                        next[idx] = spec.copy(rotationDeg = updatedRot)
                                        onUpdatePages(next)
                                    }
                                )
                                TactileCircleIconButton(
                                    icon = Icons.Default.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_duplicate_page),
                                    enabled = effectivePages.size < 64,
                                    size = 36.dp,
                                    onClick = {
                                        val next = effectivePages.toMutableList()
                                        next.add(idx + 1, spec.copy())
                                        onUpdatePages(next)
                                    }
                                )
                                TactileCircleIconButton(
                                    icon = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.cd_delete_page),
                                    enabled = effectivePages.size > 1,
                                    size = 36.dp,
                                    onClick = {
                                        if (effectivePages.size > 1) {
                                            val next = effectivePages.toMutableList().apply { removeAt(idx) }
                                            onUpdatePages(next)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SignPdfTaskControls(
    file: SelectedFileInfo?,
    strokes: List<SignatureStroke>,
    typedName: String,
    targetPage: Int,
    allPages: Boolean,
    placement: SignaturePlacement,
    onUpdateSignature: (List<SignatureStroke>, String, Int, Boolean, SignaturePlacement) -> Unit
) {
    val colors = meldColors
    val pdfFile = file?.file?.takeIf { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
    val totalPages = (file?.pageCount ?: 4).coerceAtLeast(1)
    val clampedPage = targetPage.coerceIn(1, totalPages)

    val latestStrokes by rememberUpdatedState(strokes)
    val latestTypedName by rememberUpdatedState(typedName)
    val latestPage by rememberUpdatedState(clampedPage)
    val latestAllPages by rememberUpdatedState(allPages)
    val latestPlacement by rememberUpdatedState(placement)
    val activeDragPoints = remember { mutableStateListOf<SignaturePoint>() }

    var pagePreview by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(pdfFile?.absolutePath, clampedPage) {
        pagePreview = if (pdfFile != null) {
            withContext(Dispatchers.IO) {
                renderPdfPagePreview(pdfFile, maxDim = 540, pageIndex0Based = clampedPage - 1)
            }
        } else null
    }
    DisposableEffect(pagePreview) {
        val bmp = pagePreview
        onDispose {
            if (bmp != null && !bmp.isRecycled) bmp.recycle()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SignPdfStage()

        TactileCard(
            backgroundColor = colors.surface,
            cornerRadius = MeldDimens.CardCorner,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.sign_pad_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TactileChipPill(
                            label = stringResource(R.string.sign_undo),
                            selected = false,
                            onClick = {
                                if (strokes.isNotEmpty()) {
                                    onUpdateSignature(strokes.dropLast(1), typedName, clampedPage, allPages, placement)
                                }
                            }
                        )
                        TactileChipPill(
                            label = stringResource(R.string.sign_clear),
                            selected = false,
                            onClick = {
                                onUpdateSignature(emptyList(), "", clampedPage, allPages, placement)
                            }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.paperFill,
                    border = BorderStroke(1.8.dp, colors.inkOnAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        activeDragPoints.clear()
                                        val w = max(1f, size.width.toFloat())
                                        val h = max(1f, size.height.toFloat())
                                        activeDragPoints.add(
                                            SignaturePoint(
                                                (down.position.x / w).coerceIn(0f, 1f),
                                                (down.position.y / h).coerceIn(0f, 1f)
                                            )
                                        )
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pointer = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                                ?: break
                                            pointer.consume()
                                            if (!pointer.pressed) break
                                            activeDragPoints.add(
                                                SignaturePoint(
                                                    (pointer.position.x / w).coerceIn(0f, 1f),
                                                    (pointer.position.y / h).coerceIn(0f, 1f)
                                                )
                                            )
                                        }
                                        if (activeDragPoints.isNotEmpty()) {
                                            val finished = SignatureStroke(activeDragPoints.toList())
                                            activeDragPoints.clear()
                                            onUpdateSignature(
                                                latestStrokes + finished,
                                                latestTypedName,
                                                latestPage,
                                                latestAllPages,
                                                latestPlacement
                                            )
                                        }
                                    }
                                }
                        ) {
                            drawLine(
                                color = colors.inkOnAccent.copy(alpha = 0.25f),
                                start = Offset(size.width * 0.06f, size.height * 0.78f),
                                end = Offset(size.width * 0.94f, size.height * 0.78f),
                                strokeWidth = 1.5.dp.toPx()
                            )
                            val allVisibleStrokes = strokes + if (activeDragPoints.isNotEmpty()) {
                                listOf(SignatureStroke(activeDragPoints.toList()))
                            } else {
                                emptyList()
                            }
                            for (stroke in allVisibleStrokes) {
                                val pts = stroke.points
                                if (pts.size == 1) {
                                    drawCircle(
                                        color = colors.inkOnAccent,
                                        radius = 2.5.dp.toPx(),
                                        center = Offset(pts[0].x * size.width, pts[0].y * size.height)
                                    )
                                } else if (pts.size > 1) {
                                    val path = Path()
                                    pts.forEachIndexed { i, p ->
                                        val x = p.x * size.width
                                        val y = p.y * size.height
                                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = colors.inkOnAccent,
                                        style = Stroke(
                                            width = 3.2.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }

                        if (strokes.isEmpty() && activeDragPoints.isEmpty()) {
                            Text(
                                text = stringResource(R.string.sign_pad_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkOnAccent.copy(alpha = 0.55f),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }

                MeldOutlinedTextField(
                    value = typedName,
                    onValueChange = { updated ->
                        onUpdateSignature(strokes, updated.take(40), clampedPage, allPages, placement)
                    },
                    labelText = stringResource(R.string.sign_typed_label),
                    modifier = Modifier.fillMaxWidth()
                )

                if (strokes.isEmpty() && typedName.isBlank()) {
                    Text(
                        text = stringResource(R.string.sign_need_signature_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        pagePreview?.let { bmp ->
            val previewAspect = (bmp.width.toFloat() / max(1f, bmp.height.toFloat())).coerceIn(0.45f, 2.2f)
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = MeldDimens.CardCorner,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(previewAspect)
                            .background(colors.paperFill)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = stringResource(R.string.tool_sign_pdf_title),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val boxL = size.width * placement.leftNorm
                            val boxT = size.height * placement.topNorm
                            val boxW = size.width * placement.widthNorm
                            val boxH = size.height * placement.heightNorm
                            val hasTyped = typedName.isNotBlank()
                            val hasStrokes = strokes.any { it.points.isNotEmpty() }
                            val drawAreaH = if (hasTyped && hasStrokes) boxH * 0.72f else boxH

                            drawRect(
                                color = colors.coral.copy(alpha = 0.14f),
                                topLeft = Offset(boxL, boxT),
                                size = Size(boxW, boxH)
                            )
                            drawRect(
                                color = colors.coral,
                                topLeft = Offset(boxL, boxT),
                                size = Size(boxW, boxH),
                                style = Stroke(width = 1.8.dp.toPx())
                            )

                            val padAspect = 2.4f
                            val fitW: Float
                            val fitH: Float
                            if (boxW / max(1f, drawAreaH) > padAspect) {
                                fitH = drawAreaH
                                fitW = fitH * padAspect
                            } else {
                                fitW = boxW
                                fitH = fitW / padAspect
                            }
                            val strokeL = boxL + (boxW - fitW) * 0.5f
                            val strokeT = boxT + (drawAreaH - fitH) * 0.5f

                            for (stroke in strokes) {
                                val pts = stroke.points
                                if (pts.size == 1) {
                                    drawCircle(
                                        color = colors.inkOnAccent,
                                        radius = 1.8.dp.toPx(),
                                        center = Offset(strokeL + pts[0].x * fitW, strokeT + pts[0].y * fitH)
                                    )
                                } else if (pts.size > 1) {
                                    val path = Path()
                                    pts.forEachIndexed { idx, pt ->
                                        val px = strokeL + pt.x * fitW
                                        val py = strokeT + pt.y * fitH
                                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                    }
                                    drawPath(
                                        path = path,
                                        color = colors.inkOnAccent,
                                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
                            drawLine(
                                color = colors.inkOnAccent.copy(alpha = 0.45f),
                                start = Offset(boxL, boxT + drawAreaH),
                                end = Offset(boxL + boxW, boxT + drawAreaH),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        if (typedName.isNotBlank()) {
                            val hasStrokes = strokes.any { it.points.isNotEmpty() }
                            Text(
                                text = typedName.trim().take(24),
                                fontSize = if (hasStrokes) 7.sp else 9.sp,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.inkOnAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(
                                        when (placement) {
                                            SignaturePlacement.BOTTOM_LEFT -> Alignment.BottomStart
                                            SignaturePlacement.BOTTOM_CENTER -> Alignment.BottomCenter
                                            SignaturePlacement.BOTTOM_RIGHT -> Alignment.BottomEnd
                                        }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 22.dp)
                            )
                        }
                    }
                }
            }
        }

        MeldAdaptiveChipRow(horizontalSpacing = 8.dp) {
            SignaturePlacement.entries.forEach { slot ->
                TactileChipPill(
                    label = stringResource(slot.labelRes),
                    selected = placement == slot,
                    onClick = {
                        onUpdateSignature(strokes, typedName, clampedPage, allPages, slot)
                    }
                )
            }
        }

        if (totalPages > 1) {
            MeldAdaptiveChipRow(horizontalSpacing = 8.dp) {
                TactileChipPill(
                    label = stringResource(R.string.sign_scope_page_only, clampedPage),
                    selected = !allPages,
                    onClick = {
                        onUpdateSignature(strokes, typedName, clampedPage, false, placement)
                    }
                )
                TactileChipPill(
                    label = stringResource(R.string.sign_scope_all_pages),
                    selected = allPages,
                    onClick = {
                        onUpdateSignature(strokes, typedName, clampedPage, true, placement)
                    }
                )
            }

            if (!allPages) {
                PageStepperCard(
                    title = stringResource(R.string.sign_page_stepper_label, totalPages),
                    value = clampedPage,
                    onMinus = {
                        onUpdateSignature(strokes, typedName, max(1, clampedPage - 1), false, placement)
                    },
                    onPlus = {
                        onUpdateSignature(strokes, typedName, min(totalPages, clampedPage + 1), false, placement)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
