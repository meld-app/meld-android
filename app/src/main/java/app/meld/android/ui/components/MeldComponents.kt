package app.meld.android.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meld.android.R
import app.meld.android.engine.PptxEngine
import app.meld.android.engine.pptx.PptxCanvasRenderer
import app.meld.android.engine.pptx.PptxFontResolver
import app.meld.android.engine.pptx.PptxOoxmlParser
import app.meld.android.model.ConversionResult
import app.meld.android.ui.MeldAdaptiveLayout
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.MeldMotion
import app.meld.android.ui.theme.meldColors
import app.meld.android.ui.theme.rememberReduceMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.zip.ZipFile
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TactileCard(
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MeldDimens.CardCorner,
    elevationOffset: Dp = 3.dp,
    borderColor: Color = meldColors.border,
    shadowColor: Color = meldColors.hardShadow,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberReduceMotion()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val pressPx = with(density) { elevationOffset.toPx() }
    val pressProgress by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = MeldMotion.PRESS_MS, easing = MeldMotion.EaseOut),
        label = "cardPress"
    )

    Box(
        modifier = modifier.graphicsLayer {
            if (!reduceMotion && onClick != null) {
                val s = 1f - 0.018f * pressProgress
                scaleX = s
                scaleY = s
            }
        },
        propagateMinConstraints = true
    ) {
        if (elevationOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = elevationOffset)
                    .clip(shape)
                    .background(shadowColor)
            )
        }

        val clickModifier = if (onClick != null) {
            Modifier
                .graphicsLayer {
                    if (!reduceMotion) {
                        translationY = pressPx * pressProgress
                    }
                }
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = androidx.compose.ui.semantics.Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
        } else {
            Modifier
                .clip(shape)
        }

        Surface(
            modifier = clickModifier,
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(MeldDimens.StrokeWidth, borderColor)
        ) {
            Box(content = content)
        }
    }
}

@Composable
fun TactileCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = meldColors.surface,
    iconTint: Color = meldColors.textPrimary,
    borderColor: Color = meldColors.border,
    size: Dp = 44.dp,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (!reduceMotion && enabled && isPressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = MeldMotion.PRESS_MS, easing = MeldMotion.EaseOut),
        label = "circlePressScale"
    )

    // Visual circle can be small, but the touch target is always at least 48dp (WCAG 2.5.8 / Material).
    val touchSize = if (size < 48.dp) 48.dp else size
    Box(
        modifier = modifier
            .size(touchSize)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .graphicsLayer {
                alpha = if (enabled) 1f else 0.36f
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            shape = CircleShape,
            color = backgroundColor,
            border = BorderStroke(MeldDimens.StrokeWidth, borderColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun TactileChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = meldColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (!reduceMotion && isPressed) 0.95f else 1f,
        animationSpec = tween(durationMillis = MeldMotion.PRESS_MS, easing = MeldMotion.EaseOut),
        label = "chipPressScale"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                this.selected = selected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            shape = RoundedCornerShape(22.dp),
            color = if (selected) colors.chipSelectedBg else colors.surface,
            border = BorderStroke(MeldDimens.StrokeWidth, colors.border)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.chipSelectedContent else colors.textPrimary,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

/**
 * Shared warm-stationery outlined input field used across search bars and task parameter forms.
 */
@Composable
fun MeldOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    labelText: String? = null,
    placeholderText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    cornerRadius: Dp = 18.dp,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    imeAction: ImeAction? = null,
    onImeAction: (() -> Unit)? = null
) {
    val colors = meldColors
    val resolvedOptions = if (imeAction != null) {
        keyboardOptions.copy(imeAction = imeAction)
    } else {
        keyboardOptions
    }
    val resolvedActions = if (onImeAction != null) {
        KeyboardActions(
            onSearch = { onImeAction() },
            onDone = { onImeAction() }
        )
    } else {
        keyboardActions
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = labelText?.let { txt -> { Text(txt) } },
        placeholder = placeholderText?.let { txt -> { Text(txt) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        keyboardOptions = resolvedOptions,
        keyboardActions = resolvedActions,
        shape = RoundedCornerShape(cornerRadius),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            focusedBorderColor = colors.border,
            unfocusedBorderColor = colors.border,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedLabelColor = colors.textPrimary,
            unfocusedLabelColor = colors.textSecondary,
            focusedPlaceholderColor = colors.textSecondary,
            unfocusedPlaceholderColor = colors.textSecondary,
            cursorColor = colors.coral
        ),
        modifier = modifier
    )
}

/**
 * Displays filter or option chips in a single horizontal scroller at standard font sizes and wraps
 * them into a multi-line FlowRow when large accessibility font scales are active.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeldAdaptiveChipRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(LocalDensity.current.fontScale)
    if (largeFont) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
        ) {
            content()
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

@Composable
fun TactilePillButton(
    text: String,
    icon: ImageVector? = null,
    backgroundColor: Color = meldColors.coral,
    contentColor: Color = if (
        backgroundColor == meldColors.surface ||
        backgroundColor == meldColors.warmSurface ||
        backgroundColor == meldColors.canvas
    ) {
        meldColors.textPrimary
    } else {
        meldColors.inkOnAccent
    },
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    fillWidth: Boolean = true,
    customContent: (@Composable () -> Unit)? = null
) {
    val colors = meldColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberReduceMotion()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val pressPx = with(density) { 3.dp.toPx() }
    val pressProgress by animateFloatAsState(
        targetValue = if (enabled && isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = MeldMotion.PRESS_MS, easing = MeldMotion.EaseOut),
        label = "pillBtnPress"
    )

    val btnShape = RoundedCornerShape(height / 2)

    Box(
        modifier = modifier.padding(bottom = 3.dp),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 3.dp)
                .clip(btnShape)
                .background(colors.hardShadow)
        )

        Surface(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .defaultMinSize(minHeight = height)
                .graphicsLayer {
                    if (!reduceMotion) {
                        translationY = pressPx * pressProgress
                        val s = 1f - 0.015f * pressProgress
                        scaleX = s
                        scaleY = s
                    }
                }
                .clip(btnShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                ),
            shape = btnShape,
            color = backgroundColor,
            border = BorderStroke(MeldDimens.StrokeWidth, colors.border)
        ) {
            if (customContent != null) {
                Box(
                    modifier = Modifier
                        .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    customContent()
                }
            } else {
                Row(
                    modifier = Modifier
                        .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                        .padding(horizontal = if (fillWidth) 16.dp else 14.dp, vertical = if (fillWidth) 12.dp else 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun WorkingDocumentIllustration(
    extension: String,
    modifier: Modifier = Modifier,
    lineFractions: List<Float> = listOf(1f, 1f, 1f, 1f, 1f)
) {
    val colors = meldColors
    Canvas(modifier = modifier.size(72.dp, 90.dp)) {
        val w = size.width
        val h = size.height
        val cornerFold = 14.dp.toPx()

        val path = Path().apply {
            moveTo(2.dp.toPx(), 6.dp.toPx())
            lineTo(w - cornerFold, 3.dp.toPx())
            lineTo(w - 2.dp.toPx(), cornerFold + 5.dp.toPx())
            lineTo(w - 4.dp.toPx(), h - 2.dp.toPx())
            lineTo(5.dp.toPx(), h - 4.dp.toPx())
            close()
        }

        drawPath(path = path, color = colors.paperFill)
        drawPath(
            path = path,
            color = colors.paperStroke,
            style = Stroke(width = 2.dp.toPx())
        )

        val l0 = lineFractions.getOrElse(0) { 1f }.coerceIn(0f, 1f)
        val l1 = lineFractions.getOrElse(1) { 1f }.coerceIn(0f, 1f)
        val l2 = lineFractions.getOrElse(2) { 1f }.coerceIn(0f, 1f)
        val l3 = lineFractions.getOrElse(3) { 1f }.coerceIn(0f, 1f)
        val l4 = lineFractions.getOrElse(4) { 1f }.coerceIn(0f, 1f)
        val isSlideDeck = extension.equals("pptx", ignoreCase = true)

        if (l0 > 0.01f) {
            drawRoundRect(
                color = if (isSlideDeck) colors.coral else colors.paperStroke,
                topLeft = Offset(13.dp.toPx(), 16.dp.toPx()),
                size = Size((w * (if (isSlideDeck) 0.56f else 0.44f)) * l0, 7.5.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
        }

        if (isSlideDeck) {
            // Subtle 16:9 slide frame inside the tilted paper sheet for .pptx files
            val frameTop = 31.dp.toPx()
            val frameH = 30.dp.toPx()
            val frameW = (w * 0.64f) * l1
            if (frameW > 4f) {
                drawRoundRect(
                    color = colors.paperStroke,
                    topLeft = Offset(13.dp.toPx(), frameTop),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
            if (l2 > 0.01f) {
                drawRoundRect(
                    color = colors.paperLine,
                    topLeft = Offset(18.dp.toPx(), frameTop + 8.dp.toPx()),
                    size = Size((w * 0.42f) * l2, 4.2.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
            if (l3 > 0.01f) {
                drawRoundRect(
                    color = colors.paperLine,
                    topLeft = Offset(18.dp.toPx(), frameTop + 17.dp.toPx()),
                    size = Size((w * 0.30f) * l3, 4.2.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
            if (l4 > 0.01f) {
                drawRoundRect(
                    color = colors.paperLine,
                    topLeft = Offset(13.dp.toPx(), 68.dp.toPx()),
                    size = Size((w * 0.46f) * l4, 4.2.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
        } else {
            val lineColor = colors.paperLine
            val fullLineW = w * 0.64f
            val leftX = 13.dp.toPx()
            val ys = listOf(31.dp.toPx(), 41.dp.toPx(), 51.dp.toPx(), 61.dp.toPx())
            val widths = listOf(fullLineW * l1, fullLineW * l2, fullLineW * l3, (fullLineW * 0.78f) * l4)

            for (idx in ys.indices) {
                if (widths[idx] > 1f) {
                    drawRoundRect(
                        color = lineColor,
                        topLeft = Offset(leftX, ys[idx]),
                        size = Size(widths[idx], 4.2.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun TactileRulerSlider(
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    valueLabel: String? = null
) {
    val colors = meldColors
    val safeMax = maxValue.coerceAtLeast(minValue + 10)
    val clampedValue = value.coerceIn(minValue, safeMax)
    val rawFraction = ((clampedValue - minValue).toFloat() / (safeMax - minValue).toFloat()).coerceIn(0f, 1f)
    val reduceMotion = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current
    var lastHapticStep by remember { mutableIntStateOf(clampedValue / 5) }

    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = if (reduceMotion) tween(80) else MeldMotion.snapSpring(),
        label = "rulerNeedleFraction"
    )

    fun dispatchValue(frac: Float) {
        val snapped = minValue + (frac * (safeMax - minValue)).roundToInt()
        val step = snapped / 5
        if (step != lastHapticStep) {
            lastHapticStep = step
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onValueChange(snapped)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = clampedValue.toFloat(),
                    range = minValue.toFloat()..safeMax.toFloat(),
                    steps = (safeMax - minValue - 1).coerceAtLeast(0)
                )
                stateDescription = valueLabel ?: clampedValue.toString()
                setProgress { target ->
                    val newVal = target.roundToInt().coerceIn(minValue, safeMax)
                    if (newVal != clampedValue) {
                        onValueChange(newVal)
                        true
                    } else {
                        false
                    }
                }
            }
            .pointerInput(minValue, safeMax) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    dispatchValue(frac)
                }
            }
            .pointerInput(minValue, safeMax) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    dispatchValue(frac)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tickCount = 24
            val usableWidth = size.width - 16.dp.toPx()
            val startX = 8.dp.toPx()
            val bottomY = size.height - 6.dp.toPx()

            for (i in 0..tickCount) {
                val x = startX + (i.toFloat() / tickCount) * usableWidth
                val tickH = if (i % 4 == 0) 28.dp.toPx() else 16.dp.toPx()
                drawLine(
                    color = colors.inkOnAccent,
                    start = Offset(x, bottomY - tickH),
                    end = Offset(x, bottomY),
                    strokeWidth = 2.dp.toPx()
                )
            }

            val needleX = startX + animatedFraction * usableWidth
            val needleWidth = 8.dp.toPx()
            val needleHeight = 52.dp.toPx()
            drawRoundRect(
                color = colors.coral,
                topLeft = Offset(needleX - needleWidth / 2f, bottomY - needleHeight),
                size = Size(needleWidth, needleHeight),
                cornerRadius = CornerRadius(needleWidth / 2f)
            )
            drawRoundRect(
                color = colors.inkOnAccent,
                topLeft = Offset(needleX - needleWidth / 2f, bottomY - needleHeight),
                size = Size(needleWidth, needleHeight),
                cornerRadius = CornerRadius(needleWidth / 2f),
                style = Stroke(width = 1.8.dp.toPx())
            )
        }
    }
}

@Composable
fun BeforeAfterComparisonCard(
    nowLabel: String,
    afterLabel: String,
    afterRatio: Float
) {
    val colors = meldColors
    val reduceMotion = rememberReduceMotion()
    val animatedRatio by animateFloatAsState(
        targetValue = afterRatio.coerceIn(0.18f, 0.96f),
        animationSpec = if (reduceMotion) tween(100) else MeldMotion.snapSpring(),
        label = "afterBarRatio"
    )

    val largeFont = MeldAdaptiveLayout.isLargeFontScale(LocalDensity.current.fontScale)

    TactileCard(
        backgroundColor = colors.surface,
        cornerRadius = 22.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BeforeAfterBarRow(
                label = stringResource(R.string.before_now_label),
                sizeLabel = nowLabel,
                barColor = colors.track,
                textColor = colors.textPrimary,
                barFraction = 1f,
                largeFont = largeFont
            )
            BeforeAfterBarRow(
                label = stringResource(R.string.after_target_label),
                sizeLabel = afterLabel,
                barColor = colors.mint,
                textColor = colors.inkOnAccent,
                barFraction = animatedRatio,
                largeFont = largeFont
            )
        }
    }
}

@Composable
private fun BeforeAfterBarRow(
    label: String,
    sizeLabel: String,
    barColor: Color,
    textColor: Color,
    barFraction: Float,
    largeFont: Boolean
) {
    val colors = meldColors
    val barContent: @Composable (Modifier) -> Unit = { containerMod ->
        Box(modifier = containerMod) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFraction)
                    .defaultMinSize(minWidth = if (largeFont) 92.dp else 68.dp, minHeight = 34.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(barColor)
                    .border(MeldDimens.StrokeWidth, colors.border, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = sizeLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = textColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }
        }
    }

    if (largeFont) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
            barContent(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.widthIn(min = 48.dp)
            )
            barContent(Modifier.weight(1f))
        }
    }
}

@Composable
fun ResultShowcaseCard(
    result: ConversionResult,
    modifier: Modifier = Modifier,
    onInspect: (() -> Unit)? = null
) {
    val reduceMotion = rememberReduceMotion()
    val haptic = LocalHapticFeedback.current

    var previewState by remember { mutableStateOf<Pair<Boolean, Bitmap?>>(false to null) }
    LaunchedEffect(
        result.outputFile.absolutePath,
        result.outputSizeBytes,
        result.durationMs
    ) {
        previewState = false to null
        val bmp = withContext(Dispatchers.IO) {
            val ext = result.outputFile.extension.lowercase()
            when {
                !result.outputFile.exists() -> null
                ext in setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif") ->
                    decodeBoundedBitmap(result.outputFile, maxDim = 1080)
                ext == "pdf" ->
                    renderPdfPagePreview(result.outputFile, maxDim = 1080)
                ext == "pptx" ->
                    renderPptxFirstSlidePreview(result.outputFile, maxDim = 1080)
                else -> null
            }
        }
        previewState = true to bmp
    }
    val (previewLoaded, previewBitmap) = previewState

    DisposableEffect(previewBitmap) {
        val bmp = previewBitmap
        onDispose {
            if (bmp != null && !bmp.isRecycled) {
                bmp.recycle()
            }
        }
    }

    // Passes review-animations rule: NEVER animate from scale(0) — start from 0.90f + opacity
    val fanProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val badgeReveal = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val checkDraw = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val ringPulse = remember { Animatable(0f) }

    val idlePhaseState: State<Float>? = if (reduceMotion) {
        null
    } else {
        val infinite = rememberInfiniteTransition(label = "resultIdleFloat")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "idlePhase"
        )
    }

    LaunchedEffect(result.outputFile.absolutePath, result.durationMs) {
        if (reduceMotion) {
            fanProgress.snapTo(1f)
            badgeReveal.snapTo(1f)
            checkDraw.snapTo(1f)
            ringPulse.snapTo(1f)
            return@LaunchedEffect
        }
        fanProgress.snapTo(0f)
        badgeReveal.snapTo(0f)
        checkDraw.snapTo(0f)
        ringPulse.snapTo(0f)

        launch {
            fanProgress.animateTo(
                1f,
                animationSpec = tween(durationMillis = 280, easing = MeldMotion.EaseOut)
            )
        }
        launch {
            delay(110)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            badgeReveal.animateTo(
                1f,
                animationSpec = tween(durationMillis = 220, easing = MeldMotion.EaseOvershoot)
            )
        }
        launch {
            delay(130)
            ringPulse.animateTo(
                1f,
                animationSpec = tween(durationMillis = 480, easing = MeldMotion.EaseOut)
            )
        }
        launch {
            delay(180)
            checkDraw.animateTo(
                1f,
                animationSpec = tween(durationMillis = 200, easing = MeldMotion.EaseOut)
            )
        }
    }

    val colors = meldColors
    val density = LocalDensity.current
    val renderedPreview = previewBitmap
    val ext = result.outputFile.extension.lowercase()
    val expectsBitmapPreview = ext in setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "pdf", "pptx")
    val showcaseState = when {
        renderedPreview != null && !renderedPreview.isRecycled -> 2
        !previewLoaded && expectsBitmapPreview -> 0
        else -> 1
    }

    Box(modifier = modifier.fillMaxWidth()) {
        TactileCard(
            backgroundColor = colors.lavender,
            cornerRadius = 26.dp,
            onClick = onInspect,
            modifier = Modifier
                .fillMaxWidth()
                .height(225.dp)
        ) {
            AnimatedContent(
                targetState = showcaseState,
                transitionSpec = {
                    if (reduceMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (fadeIn(tween(durationMillis = 180, easing = MeldMotion.EaseOut)) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = tween(durationMillis = 180, easing = MeldMotion.EaseOut)
                            )) togetherWith
                            fadeOut(tween(durationMillis = 120, easing = MeldMotion.EaseOut))
                    }
                },
                label = "resultPreviewEntrance"
            ) { state ->
                if (state == 2 && renderedPreview != null && !renderedPreview.isRecycled) {
                    val leftOffPx = with(density) { (-46f * fanProgress.value).dp.toPx() }
                    val rightOffPx = with(density) { (32f * fanProgress.value).dp.toPx() }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxHeight(0.88f)
                                .width(145.dp)
                                .graphicsLayer {
                                    translationX = leftOffPx
                                    rotationZ = -5f * fanProgress.value
                                    alpha = 0.6f + 0.4f * fanProgress.value
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.paperFill,
                            border = BorderStroke(2.dp, colors.paperStroke)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip,
                                    color = colors.paperStroke
                                )
                                repeat(4) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(20.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.paperLine.copy(alpha = 0.65f))
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxHeight(0.92f)
                                .width(155.dp)
                                .graphicsLayer {
                                    val bob = if (idlePhaseState != null) {
                                        sin(idlePhaseState.value * 2f * PI.toFloat())
                                    } else {
                                        0f
                                    }
                                    translationX = rightOffPx
                                    translationY = 2.5.dp.toPx() * bob
                                    rotationZ = 3.5f * fanProgress.value + 1.0f * bob
                                    val s = 0.94f + 0.06f * fanProgress.value
                                    scaleX = s
                                    scaleY = s
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.paperFill,
                            border = BorderStroke(2.dp, colors.paperStroke)
                        ) {
                            Image(
                                bitmap = renderedPreview.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_result_preview),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            )
                        }
                    }
                } else if (state == 1) {
                    val previewContext = LocalContext.current
                    var previewText by remember { mutableStateOf(result.summary) }
                    LaunchedEffect(
                        result.outputFile.absolutePath,
                        result.outputSizeBytes,
                        result.durationMs
                    ) {
                        previewText = withContext(Dispatchers.IO) {
                            buildRichOutputPreview(previewContext, result)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TactileCard(
                            backgroundColor = colors.surface,
                            cornerRadius = 16.dp,
                            elevationOffset = 2.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = 0.94f + 0.06f * fanProgress.value
                                    scaleX = s
                                    scaleY = s
                                }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = result.outputFile.extension.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.coral
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = previewText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 5
                                )
                            }
                        }
                    }
                } else {
                    // Blank paper frame while bitmap decodes on Dispatchers.IO so text card doesn't flash.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxHeight(0.92f)
                                .width(155.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.paperFill.copy(alpha = 0.72f),
                            border = BorderStroke(2.dp, colors.paperStroke.copy(alpha = 0.25f))
                        ) {}
                    }
                }
            }
        }

        // Expanding Sonar Ring on completion (`ToolMotion.dc.html .rg`)
        if (!reduceMotion && ringPulse.value in 0.02f..0.98f) {
            val ringScale = 0.85f + 0.85f * ringPulse.value
            val ringAlpha = (1f - ringPulse.value) * 0.72f
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-10).dp, y = (-10).dp)
                    .size(52.dp)
                    .graphicsLayer {
                        scaleX = ringScale
                        scaleY = ringScale
                        alpha = ringAlpha
                    }
                    .border(2.5.dp, colors.coral, CircleShape)
            )
        }

        // Signature Coral Checkmark Badge — starts from 0.90f (never scale(0)) + animates checkmark stroke
        val badgeScale = 0.90f + 0.10f * badgeReveal.value
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-10).dp, y = (-10).dp)
                .size(52.dp)
                .graphicsLayer {
                    scaleX = badgeScale
                    scaleY = badgeScale
                    alpha = badgeReveal.value.coerceIn(0f, 1f)
                },
            shape = CircleShape,
            color = colors.coral,
            border = BorderStroke(MeldDimens.StrokeWidth, colors.border)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val fullCheck = Path().apply {
                    moveTo(size.width * 0.12f, size.height * 0.54f)
                    lineTo(size.width * 0.40f, size.height * 0.80f)
                    lineTo(size.width * 0.90f, size.height * 0.22f)
                }
                val pm = PathMeasure()
                pm.setPath(fullCheck, false)
                val seg = Path()
                pm.getSegment(0f, pm.length * checkDraw.value.coerceIn(0f, 1f), seg, true)
                drawPath(
                    path = seg,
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
}

private fun decodeBoundedBitmap(file: File, maxDim: Int = 1080): Bitmap? {
    return runCatching {
        app.meld.android.engine.ImageEngine.decodeNormalizedBitmap(file, maxDimension = maxDim)
    }.getOrNull()
}

private fun readBoundedText(reader: java.io.Reader, maxChars: Int): String {
    val buf = CharArray(maxChars)
    var total = 0
    while (total < maxChars) {
        val n = reader.read(buf, total, maxChars - total)
        if (n <= 0) break
        total += n
    }
    return String(buf, 0, total)
}

private fun buildRichOutputPreview(context: Context, result: ConversionResult): String {
    val file = result.outputFile
    val ext = file.extension.lowercase()
    return runCatching {
        when {
            !file.exists() -> result.summary
            ext in setOf("json", "md", "txt", "html") ->
                file.bufferedReader().use { readBoundedText(it, 240) }
            ext == "zip" -> ZipFile(file).use { zf ->
                val entries = zf.entries().asSequence().take(5).joinToString("\n") { "• ${it.name}" }
                val count = zf.size()
                val itemsLabel = context.resources.getQuantityString(R.plurals.preview_zip_items, count, count)
                context.getString(R.string.preview_zip_header, itemsLabel, entries)
            }
            ext == "wav" && file.length() >= 44 -> {
                val hdr = ByteArray(44)
                file.inputStream().use { it.read(hdr) }
                val bb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN)
                val ch = bb.getShort(22).toInt().coerceAtLeast(1)
                val sr = bb.getInt(24).coerceAtLeast(8000)
                val dataBytes = (file.length() - 44L).coerceAtLeast(0L)
                val secs = dataBytes.toDouble() / (sr * ch * 2.0)
                val chLabel = context.getString(if (ch == 2) R.string.audio_stereo else R.string.audio_mono)
                context.getString(
                    R.string.preview_wav_header,
                    sr,
                    chLabel,
                    String.format(Locale.US, "%.1fs", secs)
                )
            }
            ext == "docx" -> ZipFile(file).use { zf ->
                val docEntry = zf.getEntry("word/document.xml")
                val plain = if (docEntry != null) {
                    zf.getInputStream(docEntry).bufferedReader().use { readBoundedText(it, 4096) }
                        .replace(Regex("<[^>]+>"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                } else ""
                context.getString(R.string.preview_docx_header, plain.take(180))
            }
            ext == "pptx" -> {
                val slides = PptxEngine.countSlides(file) ?: 0
                context.getString(R.string.preview_pptx_header, slides)
            }
            else -> context.getString(
                R.string.preview_fallback_header,
                context.getString(result.tool.titleRes),
                result.summary
            )
        }
    }.getOrElse { result.summary }
}

internal fun decodePreviewBitmap(file: File, maxDim: Int = 1080): Bitmap? =
    decodeBoundedBitmap(file, maxDim)

internal data class ZipInspectEntry(
    val name: String,
    val sizeBytes: Long,
    val isDirectory: Boolean = false
)

internal fun readZipInspectEntries(zipFile: File, maxEntries: Int = 200): List<ZipInspectEntry> {
    if (!zipFile.isFile) return emptyList()
    return runCatching {
        ZipFile(zipFile).use { zf ->
            zf.entries().asSequence()
                .take(maxEntries)
                .map { entry ->
                    ZipInspectEntry(
                        name = entry.name,
                        sizeBytes = entry.size.coerceAtLeast(0L),
                        isDirectory = entry.isDirectory
                    )
                }
                .toList()
        }
    }.getOrDefault(emptyList())
}

internal fun readBoundedOutputText(file: File, maxChars: Int = 65536): Pair<String, Boolean> {
    if (!file.isFile) return "" to false
    return runCatching {
        file.bufferedReader().use { reader ->
            val buf = CharArray(maxChars + 1)
            var total = 0
            while (total < maxChars + 1) {
                val n = reader.read(buf, total, (maxChars + 1) - total)
                if (n <= 0) break
                total += n
            }
            val truncated = total > maxChars
            String(buf, 0, min(total, maxChars)) to truncated
        }
    }.getOrDefault("" to false)
}

internal fun renderPptxSlidePreview(
    pptxFile: File,
    slideIndex0Based: Int = 0,
    maxDim: Int = 1080
): Pair<Bitmap?, Int> {
    return runCatching {
        val presentation = PptxOoxmlParser.parse(pptxFile)
        val total = presentation.slides.size
        if (total == 0) return@runCatching null to 0
        val idx = slideIndex0Based.coerceIn(0, total - 1)
        val slide = presentation.slides[idx]
        val largest = max(1f, max(slide.widthPt, slide.heightPt))
        val scale = if (maxDim > 0) (maxDim.toFloat() / largest).coerceIn(0.5f, 3.0f) else 1f
        val bmpW = max(1, (slide.widthPt * scale).roundToInt())
        val bmpH = max(1, (slide.heightPt * scale).roundToInt())
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        try {
            ZipFile(pptxFile).use { zip ->
                PptxFontResolver(
                    pptxFile.parentFile ?: File("."),
                    zip,
                    presentation.embeddedFonts
                ).use { resolver ->
                    val canvas = android.graphics.Canvas(bmp)
                    canvas.drawColor(android.graphics.Color.WHITE)
                    canvas.scale(scale, scale)
                    PptxCanvasRenderer.renderSlide(canvas, zip, slide, resolver)
                }
            }
            bmp to total
        } catch (t: Throwable) {
            bmp.recycle()
            throw t
        }
    }.getOrDefault(null to 0)
}

internal fun renderPptxFirstSlidePreview(pptxFile: File, maxDim: Int = 1080): Bitmap? =
    renderPptxSlidePreview(pptxFile, slideIndex0Based = 0, maxDim = maxDim).first

internal fun countPdfPagesSafe(pdfFile: File): Int {
    if (!pdfFile.isFile) return 0
    return runCatching {
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer -> renderer.pageCount }
        }
    }.getOrDefault(0)
}

internal fun renderPdfPagePreview(
    pdfFile: File,
    maxDim: Int = 1080,
    pageIndex0Based: Int = 0
): Bitmap? {
    return runCatching {
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount > 0) {
                    val idx = pageIndex0Based.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(idx).use { page ->
                        val rawW = max(1, page.width)
                        val rawH = max(1, page.height)
                        val largest = max(rawW, rawH)
                        val scale = if (largest > maxDim && maxDim > 0) maxDim.toFloat() / largest else 1f
                        val w = max(1, (rawW * scale).toInt())
                        val h = max(1, (rawH * scale).toInt())
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        try {
                            val canvas = android.graphics.Canvas(bmp)
                            canvas.drawColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        } catch (t: Throwable) {
                            bmp.recycle()
                            throw t
                        }
                    }
                } else null
            }
        }
    }.getOrNull()
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private val pdfThumbnailDispatcher = kotlinx.coroutines.Dispatchers.IO.limitedParallelism(1)

internal suspend fun renderPdfPageThumbAt(
    pdfFile: File,
    pageIndex0Based: Int,
    maxDim: Int = 200
): Bitmap? = kotlinx.coroutines.withContext(pdfThumbnailDispatcher) {
    renderPdfPagePreview(pdfFile = pdfFile, maxDim = maxDim, pageIndex0Based = pageIndex0Based)
}

internal fun renderPdfPageThumbnails(pdfFile: File, maxPages: Int = 6, maxDim: Int = 220): List<Bitmap> {
    if (!pdfFile.isFile) return emptyList()
    return runCatching {
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = min(renderer.pageCount, maxPages.coerceAtLeast(1))
                val list = ArrayList<Bitmap>(count)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val rawW = max(1, page.width)
                        val rawH = max(1, page.height)
                        val largest = max(rawW, rawH)
                        val scale = if (largest > maxDim && maxDim > 0) maxDim.toFloat() / largest else 1f
                        val w = max(1, (rawW * scale).toInt())
                        val h = max(1, (rawH * scale).toInt())
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        try {
                            val canvas = android.graphics.Canvas(bmp)
                            canvas.drawColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            list.add(bmp)
                        } catch (t: Throwable) {
                            bmp.recycle()
                            list.forEach { if (!it.isRecycled) it.recycle() }
                            throw t
                        }
                    }
                }
                list
            }
        }
    }.getOrDefault(emptyList())
}
