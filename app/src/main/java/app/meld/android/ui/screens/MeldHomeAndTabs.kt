package app.meld.android.ui.screens

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.filled.Build
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.meld.android.BuildConfig
import app.meld.android.R
import app.meld.android.model.ConversionResult
import app.meld.android.model.HomeLayoutConfig
import app.meld.android.model.MeldCategory
import app.meld.android.model.MeldMode
import app.meld.android.model.MeldThemeMode
import app.meld.android.model.MeldToolId
import app.meld.android.model.SelectedFileInfo
import app.meld.android.ui.DockTab
import app.meld.android.ui.MeldAdaptiveLayout
import app.meld.android.ui.MeldUiState
import app.meld.android.ui.SamplePreset
import app.meld.android.ui.components.MeldAdaptiveChipRow
import app.meld.android.ui.components.MeldOpeningDriver
import app.meld.android.ui.components.MeldOutlinedTextField
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.components.WorkingDocumentIllustration
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.MeldMotion
import app.meld.android.ui.theme.meldColors
import app.meld.android.ui.theme.meldSharedToolBounds
import app.meld.android.ui.theme.rememberReduceMotion
import java.io.File
import java.util.Calendar
import kotlin.math.hypot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeldStudioHomeScreen(
    uiState: MeldUiState,
    openingDriver: MeldOpeningDriver,
    onReplayIntro: () -> Unit,
    onOpenChangeFile: () -> Unit,
    onOpenCustomizeHome: () -> Unit = {},
    onOpenRecentHistory: () -> Unit = {},
    onOpenTask: (MeldToolId) -> Unit,
    onSeeAllTools: () -> Unit,
    onOpenResult: (ConversionResult) -> Unit,
    onShareFile: (File) -> Unit,
    contentStartPadding: Dp = 20.dp,
    contentBottomPadding: Dp = 136.dp
) {
    val colors = meldColors
    val density = LocalDensity.current
    val fontScale = density.fontScale
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(fontScale)
    val greeting = stringResource(
        remember {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            when {
                hour < 12 -> R.string.greeting_morning
                hour < 17 -> R.string.greeting_afternoon
                else -> R.string.greeting_evening
            }
        }
    )

    val ext = uiState.selectedFile?.extension?.lowercase() ?: "pdf"
    val quickTriple: Triple<MeldToolId, MeldToolId, MeldToolId> = remember(ext, uiState.homeLayout) {
        uiState.homeLayout.resolveQuickTools(ext)
    }

    val slide22Px = with(density) { 22.dp.toPx() }
    val slide26Px = with(density) { 26.dp.toPx() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = contentStartPadding, end = 20.dp, top = 12.dp, bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top Brand Row: M meld (tap to replay opening!) + Works offline pill
        item {
            val brandBadge: @Composable () -> Unit = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            openingDriver.brandTarget = coords.boundsInRoot()
                        }
                        .graphicsLayer {
                            alpha = if (!openingDriver.showOverlay || openingDriver.dockToHome.value >= 0.96f) 1f else 0f
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onReplayIntro() }
                        .padding(end = 6.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = RoundedCornerShape(11.dp),
                        color = colors.coral,
                        border = BorderStroke(2.dp, colors.border)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.meld_logo),
                            contentDescription = stringResource(R.string.brand_wordmark),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.brand_wordmark),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.textPrimary
                    )
                }
            }
            val offlinePill: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier.graphicsLayer {
                        alpha = if (!openingDriver.showOverlay) 1f else openingDriver.pillAlpha.value.coerceIn(0f, 1f)
                    },
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(1.8.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.works_offline),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            softWrap = false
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
                    brandBadge()
                    offlinePill()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    brandBadge()
                    offlinePill()
                }
            }
        }

        // Human Greeting Header (staggered rh + rp from Opening.dc.html)
        item {
            val rhT = if (!openingDriver.showOverlay) 1f else openingDriver.rhAnim.value
            val rpT = if (!openingDriver.showOverlay) 1f else openingDriver.rpAnim.value
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.graphicsLayer {
                        alpha = rhT.coerceIn(0f, 1f)
                        translationY = (1f - rhT) * slide22Px
                    }
                )
                Text(
                    text = stringResource(R.string.home_subtitle_prompt),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp),
                    color = colors.textSecondary,
                    modifier = Modifier.graphicsLayer {
                        alpha = rpT.coerceIn(0f, 1f)
                        translationY = (1f - rpT) * slide22Px
                    }
                )
            }
        }

        // Hero Coral WORKING ON Card with Circular Clip Reveal expanding from sheet center!
        item {
            val file = uiState.selectedFile
            val clipFrac = if (!openingDriver.showOverlay) 1f else openingDriver.heroClip.value.coerceIn(0f, 1f)
            val heroRevealShape = GenericShape { size, _ ->
                if (clipFrac >= 0.99f) {
                    addRect(Rect(0f, 0f, size.width, size.height))
                } else if (clipFrac > 0.005f) {
                    val cx = with(density) { 56.dp.toPx() }
                    val cy = size.height / 2f
                    val maxRadius = hypot(size.width, size.height) * 1.1f
                    val radius = maxRadius * clipFrac
                    addOval(Rect(cx - radius, cy - radius, cx + radius, cy + radius))
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = if (clipFrac > 0.005f) 1f else 0f }
                    .clip(heroRevealShape)
            ) {
                TactileCard(
                    backgroundColor = colors.coral,
                    cornerRadius = 26.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    openingDriver.sheetTarget = coords.boundsInRoot()
                                }
                                .graphicsLayer {
                                    alpha = if (!openingDriver.showOverlay || openingDriver.dockToHome.value >= 0.97f) 1f else 0f
                                    rotationZ = -3f
                                }
                        ) {
                            WorkingDocumentIllustration(extension = file?.extension ?: "pdf")
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.working_on_label),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkOnAccent.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = file?.cleanTitle ?: stringResource(R.string.default_lecture_deck),
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.inkOnAccent,
                                maxLines = if (largeFont) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = file?.localizedMetaLine() ?: stringResource(R.string.tap_change_file_hint),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.inkOnAccent.copy(alpha = 0.88f)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onOpenChangeFile() },
                                shape = CircleShape,
                                color = colors.surface,
                                border = BorderStroke(MeldDimens.StrokeWidth, colors.inkOnAccent)
                            ) {
                                Text(
                                    text = stringResource(R.string.change_file),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Tools Section + All Tools Link (staggered qt, t1, t2, t3)
        item {
            val qtT = if (!openingDriver.showOverlay) 1f else openingDriver.qtAnim.value
            val t1T = if (!openingDriver.showOverlay) 1f else openingDriver.t1Anim.value
            val t2T = if (!openingDriver.showOverlay) 1f else openingDriver.t2Anim.value
            val t3T = if (!openingDriver.showOverlay) 1f else openingDriver.t3Anim.value

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = qtT.coerceIn(0f, 1f)
                            translationY = (1f - qtT) * slide22Px
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.quick_tools_heading),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Row(
                        modifier = Modifier.align(Alignment.CenterVertically),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onOpenCustomizeHome() },
                            shape = CircleShape,
                            color = colors.surface,
                            border = BorderStroke(1.5.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.customize_home),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.all_tools_count, MeldToolId.entries.size),
                            style = MaterialTheme.typography.labelMedium.copy(
                                textDecoration = TextDecoration.Underline
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSeeAllTools() }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                val primaryTool = quickTriple.first
                val topRight = quickTriple.second
                val bottomRight = quickTriple.third
                val primaryAnimModifier: Modifier.(Float) -> Modifier = { t ->
                    this.graphicsLayer {
                        alpha = t.coerceIn(0f, 1f)
                        translationY = (1f - t) * slide26Px
                        val sc = lerp(0.92f, 1f, t)
                        scaleX = sc
                        scaleY = sc
                    }
                }

                if (largeFont) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val quickCols = MeldAdaptiveLayout.toolColumnsForGridWidth(maxWidth.value, fontScale)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            QuickToolBentoCard(
                                tool = primaryTool,
                                backgroundColor = colors.butter,
                                cornerRadius = 24.dp,
                                isPrimary = true,
                                onClick = { onOpenTask(primaryTool) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .meldSharedToolBounds("tool-${primaryTool.name}")
                                    .primaryAnimModifier(t1T)
                            )
                            if (quickCols >= 2) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    QuickToolBentoCard(
                                        tool = topRight,
                                        backgroundColor = colors.mint,
                                        cornerRadius = 22.dp,
                                        isPrimary = false,
                                        onClick = { onOpenTask(topRight) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .meldSharedToolBounds("tool-${topRight.name}")
                                            .primaryAnimModifier(t2T)
                                    )
                                    QuickToolBentoCard(
                                        tool = bottomRight,
                                        backgroundColor = colors.periwinkle,
                                        cornerRadius = 22.dp,
                                        isPrimary = false,
                                        onClick = { onOpenTask(bottomRight) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .meldSharedToolBounds("tool-${bottomRight.name}")
                                            .primaryAnimModifier(t3T)
                                    )
                                }
                            } else {
                                QuickToolCompactRowCard(
                                    tool = topRight,
                                    backgroundColor = colors.mint,
                                    onClick = { onOpenTask(topRight) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .meldSharedToolBounds("tool-${topRight.name}")
                                        .primaryAnimModifier(t2T)
                                )
                                QuickToolCompactRowCard(
                                    tool = bottomRight,
                                    backgroundColor = colors.periwinkle,
                                    onClick = { onOpenTask(bottomRight) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .meldSharedToolBounds("tool-${bottomRight.name}")
                                        .primaryAnimModifier(t3T)
                                )
                            }
                        }
                    }
                } else {
                    // Asymmetric Bento Grid (min height 236dp so 1.1x–1.44x font scaling never clips)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .heightIn(min = 236.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickToolBentoCard(
                            tool = primaryTool,
                            backgroundColor = colors.butter,
                            cornerRadius = 24.dp,
                            isPrimary = true,
                            fillHeight = true,
                            onClick = { onOpenTask(primaryTool) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .meldSharedToolBounds("tool-${primaryTool.name}")
                                .primaryAnimModifier(t1T)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuickToolBentoCard(
                                tool = topRight,
                                backgroundColor = colors.mint,
                                cornerRadius = 22.dp,
                                isPrimary = false,
                                fillHeight = true,
                                onClick = { onOpenTask(topRight) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .meldSharedToolBounds("tool-${topRight.name}")
                                    .primaryAnimModifier(t2T)
                            )
                            QuickToolBentoCard(
                                tool = bottomRight,
                                backgroundColor = colors.periwinkle,
                                cornerRadius = 22.dp,
                                isPrimary = false,
                                fillHeight = true,
                                onClick = { onOpenTask(bottomRight) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .meldSharedToolBounds("tool-${bottomRight.name}")
                                    .primaryAnimModifier(t3T)
                            )
                        }
                    }
                }
            }
        }

        // Pinned / context-aware lower Home shortcuts grid
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = MeldAdaptiveLayout.toolColumnsForGridWidth(maxWidth.value, fontScale)
                val maxMoreTools = if (columns >= 3) 6 else 4
                val moreTools = remember(ext, maxMoreTools, uiState.homeLayout) {
                    uiState.homeLayout.resolveGridTools(ext, maxMoreTools)
                }
                if (moreTools.isNotEmpty()) {
                    val tints = listOf(
                        colors.lavender, colors.peach,
                        colors.periwinkle, colors.mint
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(
                                if (uiState.homeLayout.isCustom) {
                                    R.string.pinned_tools_heading
                                } else {
                                    R.string.more_for_file_heading
                                }
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary
                        )
                        moreTools.chunked(columns).forEachIndexed { rowIdx, rowTools ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowTools.forEachIndexed { colIdx, tool ->
                                    TactileCard(
                                        backgroundColor = tints[(rowIdx * columns + colIdx) % tints.size],
                                        cornerRadius = 20.dp,
                                        onClick = { onOpenTask(tool) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 64.dp)
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = iconForTool(tool),
                                                contentDescription = null,
                                                tint = colors.inkOnAccent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(tool.titleRes),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.inkOnAccent,
                                                maxLines = if (largeFont) Int.MAX_VALUE else 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                repeat(columns - rowTools.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Result Strip (`rec`) — persists across app restarts
        val recentTop = uiState.recentResults.take(3)
        if (recentTop.isNotEmpty()) {
            item {
                val recT = if (!openingDriver.showOverlay) 1f else openingDriver.recAnim.value
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = recT.coerceIn(0f, 1f)
                        translationY = (1f - recT) * slide22Px
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.recent_outputs_heading),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.recent_outputs_view_all, uiState.recentResults.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenRecentHistory() }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    }
                    recentTop.forEach { recent ->
                        TactileCard(
                            backgroundColor = colors.surface,
                            cornerRadius = 22.dp,
                            onClick = { onOpenResult(recent) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = iconForTool(recent.tool),
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(
                                            R.string.recent_title_with_ext,
                                            stringResource(recent.tool.titleRes),
                                            recent.outputFile.extension.uppercase()
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = if (largeFont) 2 else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.recent_result_meta,
                                            SelectedFileInfo.formatByteCount(recent.outputSizeBytes)
                                        ),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textSecondary
                                    )
                                }
                                TactileCircleIconButton(
                                    icon = Icons.Default.IosShare,
                                    contentDescription = stringResource(R.string.cd_share_result),
                                    onClick = { onShareFile(recent.outputFile) },
                                    backgroundColor = colors.surface,
                                    size = 40.dp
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
private fun QuickToolBentoCard(
    tool: MeldToolId,
    backgroundColor: Color,
    cornerRadius: Dp,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false
) {
    val colors = meldColors
    val badgeSize = if (isPrimary) 44.dp else 36.dp
    val iconSize = if (isPrimary) 20.dp else 18.dp
    val pad = if (isPrimary) 16.dp else 14.dp

    TactileCard(
        backgroundColor = backgroundColor,
        cornerRadius = cornerRadius,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = (if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(pad),
            verticalArrangement = if (fillHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(badgeSize),
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.8.dp, colors.inkOnAccent)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForTool(tool),
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }

            if (isPrimary) {
                Column {
                    Text(
                        text = stringResource(tool.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.inkOnAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(tool.subtitleRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkOnAccent.copy(alpha = 0.85f),
                        maxLines = if (fillHeight) 3 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = stringResource(tool.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkOnAccent
                )
            }
        }
    }
}

@Composable
private fun QuickToolCompactRowCard(
    tool: MeldToolId,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = meldColors
    TactileCard(
        backgroundColor = backgroundColor,
        cornerRadius = 22.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = colors.surface,
                border = BorderStroke(1.8.dp, colors.inkOnAccent)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForTool(tool),
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(tool.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkOnAccent
                )
                Text(
                    text = stringResource(tool.subtitleRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkOnAccent.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeldAllToolsScreen(
    uiState: MeldUiState,
    onSelectMode: (MeldMode) -> Unit,
    onSelectCategory: (MeldCategory) -> Unit,
    onToggleCompatibleOnly: (Boolean) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onOpenTask: (MeldToolId) -> Unit,
    onOpenChangeFile: () -> Unit,
    contentStartPadding: Dp = 20.dp,
    contentBottomPadding: Dp = 136.dp
) {
    val colors = meldColors
    val context = LocalContext.current
    val fontScale = LocalDensity.current.fontScale
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(fontScale)
    val activeExt = uiState.selectedFile?.extension?.lowercase()
    val compatibleCount = remember(activeExt) {
        if (activeExt == null) MeldToolId.entries.size
        else MeldToolId.entries.count { it.acceptsExtension(activeExt) }
    }
    val filtered = remember(
        uiState.selectedMode,
        uiState.selectedCategory,
        uiState.filterCompatibleOnly,
        activeExt,
        uiState.searchQuery,
        context
    ) {
        val q = uiState.searchQuery.trim().lowercase()
        MeldToolId.entries.filter { tool ->
            (uiState.selectedMode == MeldMode.ALL || tool.mode == uiState.selectedMode) &&
                (uiState.selectedCategory == MeldCategory.ALL || tool.category == uiState.selectedCategory) &&
                (!uiState.filterCompatibleOnly || activeExt == null || tool.acceptsExtension(activeExt)) &&
                (q.isEmpty() ||
                    context.getString(tool.titleRes).lowercase().contains(q) ||
                    context.getString(tool.subtitleRes).lowercase().contains(q) ||
                    context.getString(tool.badgeRes).lowercase().contains(q))
        }
    }

    val pastelCycle = listOf(
        colors.surface to true,
        colors.mint to false,
        colors.butter to false,
        colors.periwinkle to false,
        colors.lavender to false
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = contentStartPadding, end = 20.dp, top = 12.dp, bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            val titleBlock: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod) {
                    Text(
                        text = stringResource(R.string.all_tools_heading),
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(
                            R.string.working_on_inline,
                            uiState.selectedFile?.cleanTitle ?: stringResource(R.string.sample_file_fallback)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
            val changeFilePill: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onOpenChangeFile() },
                    shape = CircleShape,
                    color = colors.coral,
                    border = BorderStroke(MeldDimens.StrokeWidth, colors.border)
                ) {
                    Text(
                        text = stringResource(R.string.change_file),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.inkOnAccent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
            if (largeFont) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    titleBlock(Modifier)
                    changeFilePill()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    titleBlock(
                        Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    changeFilePill()
                }
            }
        }

        // Tactile Search Input
        item {
            MeldOutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholderText = stringResource(R.string.search_tools_placeholder),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.textPrimary
                    )
                },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = colors.textPrimary
                            )
                        }
                    }
                } else null,
                cornerRadius = 28.dp,
                imeAction = ImeAction.Search,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Mode Pills + Active File Compatibility Filter
        item {
            MeldAdaptiveChipRow {
                if (activeExt != null) {
                    TactileChipPill(
                        label = stringResource(
                            R.string.compatible_filter_chip,
                            activeExt.uppercase(),
                            compatibleCount
                        ),
                        selected = uiState.filterCompatibleOnly,
                        onClick = { onToggleCompatibleOnly(!uiState.filterCompatibleOnly) }
                    )
                }
                MeldMode.entries.forEach { mode ->
                    TactileChipPill(
                        label = stringResource(mode.labelRes),
                        selected = uiState.selectedMode == mode,
                        onClick = { onSelectMode(mode) }
                    )
                }
            }
        }

        // Category Filter Strip
        item {
            MeldAdaptiveChipRow {
                MeldCategory.entries.forEach { cat ->
                    TactileChipPill(
                        label = stringResource(cat.labelRes),
                        selected = uiState.selectedCategory == cat,
                        onClick = { onSelectCategory(cat) }
                    )
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.tools_count_summary, filtered.size, MeldToolId.entries.size),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 2.dp)
            )
        }

        // 2-Column Tactile Action Grid
        item {
            Column(
                modifier = Modifier.animateContentSize(animationSpec = MeldMotion.snapSpring()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filtered.isEmpty()) {
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = MeldDimens.CardCorner,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.no_matching_tools_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.no_matching_tools_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            TactileChipPill(
                                label = stringResource(R.string.reset_filters),
                                selected = true,
                                onClick = {
                                    onSelectMode(MeldMode.ALL)
                                    onSelectCategory(MeldCategory.ALL)
                                    onToggleCompatibleOnly(false)
                                    onSearchChange("")
                                }
                            )
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = MeldAdaptiveLayout.toolColumnsForGridWidth(maxWidth.value, fontScale)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            filtered.chunked(columns).forEachIndexed { rowIdx, rowTools ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowTools.forEachIndexed { colIdx, tool ->
                                        val (bg, isNeutral) = pastelCycle[(rowIdx * columns + colIdx) % pastelCycle.size]
                                        val cardInk = if (isNeutral) colors.textPrimary else colors.inkOnAccent
                                        val cardSubInk = if (isNeutral) colors.textSecondary else colors.inkOnAccent.copy(alpha = 0.85f)
                                        val innerChipBg = if (isNeutral) colors.warmSurface else colors.surface
                                        val innerChipBorder = if (isNeutral) colors.border else colors.inkOnAccent
                                        TactileCard(
                                            backgroundColor = bg,
                                            cornerRadius = 22.dp,
                                            onClick = { onOpenTask(tool) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .meldSharedToolBounds("tool-${tool.name}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        modifier = Modifier.size(34.dp),
                                                        shape = CircleShape,
                                                        color = innerChipBg,
                                                        border = BorderStroke(1.5.dp, innerChipBorder)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = iconForTool(tool),
                                                                contentDescription = null,
                                                                tint = colors.textPrimary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = innerChipBg,
                                                        border = BorderStroke(1.2.dp, innerChipBorder)
                                                    ) {
                                                        Text(
                                                            text = stringResource(tool.badgeRes),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 12.sp,
                                                            color = colors.textPrimary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = stringResource(tool.titleRes),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = cardInk,
                                                    maxLines = if (largeFont) Int.MAX_VALUE else 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = stringResource(tool.subtitleRes),
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                                    color = cardSubInk,
                                                    maxLines = if (largeFont) Int.MAX_VALUE else 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    repeat(columns - rowTools.size) {
                                        Spacer(modifier = Modifier.weight(1f))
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
fun MeldSettingsScreen(
    uiState: MeldUiState,
    onToggleAutoDownloads: (Boolean) -> Unit,
    onUpdateDefaultHandout: (Int) -> Unit,
    onUpdateThemeMode: (MeldThemeMode) -> Unit = {},
    onReplayIntro: () -> Unit,
    onOpenCustomizeHome: () -> Unit = {},
    onClearCache: () -> Unit = {},
    contentStartPadding: Dp = 20.dp,
    contentBottomPadding: Dp = 136.dp
) {
    val colors = meldColors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = contentStartPadding, end = 20.dp, top = 12.dp, bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.prefs_heading),
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.prefs_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }

        item { PrefsSectionLabel(stringResource(R.string.prefs_section_privacy)) }

        item {
            TactileCard(
                backgroundColor = colors.mint,
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.8.dp, colors.inkOnAccent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.privacy_promise_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkOnAccent
                        )
                        Text(
                            text = stringResource(R.string.privacy_promise_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkOnAccent.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = 22.dp,
                onClick = onClearCache,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = colors.peach,
                        border = BorderStroke(1.8.dp, colors.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = colors.inkOnAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.clear_cache_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(
                                R.string.clear_cache_subtitle,
                                SelectedFileInfo.formatByteCount(uiState.cachedStorageBytes),
                                uiState.recentResults.size
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        item { PrefsSectionLabel(stringResource(R.string.prefs_section_output)) }

        item {
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = uiState.defaultSaveToDownloads,
                            role = androidx.compose.ui.semantics.Role.Switch,
                            onValueChange = onToggleAutoDownloads
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.auto_downloads_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (uiState.defaultSaveToDownloads) {
                                stringResource(R.string.auto_downloads_on_desc)
                            } else {
                                stringResource(R.string.auto_downloads_off_desc)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = uiState.defaultSaveToDownloads,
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

        item {
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.default_handout_layout_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    MeldAdaptiveChipRow {
                        listOf(
                            2 to R.string.handout_2_up,
                            3 to R.string.handout_3_up_short,
                            4 to R.string.handout_4_up
                        ).forEach { (n, labelRes) ->
                            TactileChipPill(
                                label = stringResource(labelRes),
                                selected = uiState.options.handoutPagesPerSheet == n,
                                onClick = { onUpdateDefaultHandout(n) }
                            )
                        }
                    }
                }
            }
        }

        item { PrefsSectionLabel(stringResource(R.string.prefs_section_experience)) }

        item {
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.theme_mode_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    MeldAdaptiveChipRow {
                        MeldThemeMode.entries.forEach { mode ->
                            TactileChipPill(
                                label = stringResource(mode.labelRes),
                                selected = uiState.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) }
                            )
                        }
                    }
                }
            }
        }

        item {
            TactileCard(
                backgroundColor = colors.lavender,
                cornerRadius = 22.dp,
                onClick = onOpenCustomizeHome,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.8.dp, colors.inkOnAccent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.prefs_customize_home_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkOnAccent
                        )
                        Text(
                            text = stringResource(R.string.prefs_customize_home_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkOnAccent.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            TactileCard(
                backgroundColor = colors.butter,
                cornerRadius = 22.dp,
                onClick = onReplayIntro,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.8.dp, colors.inkOnAccent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.replay_intro_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkOnAccent
                        )
                        Text(
                            text = stringResource(R.string.replay_intro_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkOnAccent.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item { PrefsSectionLabel(stringResource(R.string.prefs_section_about)) }

        item {
            TactileCard(
                backgroundColor = colors.warmSurface,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = stringResource(R.string.about_version_title, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.about_version_subtitle, MeldToolId.entries.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PrefsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = meldColors.textSecondary,
        modifier = Modifier
            .padding(top = 6.dp, start = 4.dp)
            .semantics { heading() }
    )
}

private val MeldNavItems = listOf(
    Triple(DockTab.STUDIO, DockTab.STUDIO.labelRes, Icons.Default.GridView),
    Triple(DockTab.ALL_TOOLS, DockTab.ALL_TOOLS.labelRes, Icons.Default.Build),
    Triple(DockTab.SETTINGS, DockTab.SETTINGS.labelRes, Icons.Default.Tune)
)

@Composable
private fun MeldNavTabPill(
    tab: DockTab,
    label: String,
    icon: ImageVector,
    activeTab: DockTab,
    onSelectTab: (DockTab) -> Unit,
    minWidth: Dp,
    minHeight: Dp,
    horizontalPadding: Dp,
    cornerRadius: Dp
) {
    val colors = meldColors
    val haptic = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotion()
    val selected = tab == activeTab
    val pillBg by animateColorAsState(
        targetValue = if (selected) colors.dockSelectedBg else Color.Transparent,
        animationSpec = MeldMotion.snapSpring(),
        label = "dockPillBg"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (reduceMotion) 1f else if (selected) 1.06f else 1f,
        animationSpec = MeldMotion.popSpring(),
        label = "dockIconScale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        modifier = Modifier
            .clip(shape)
            .semantics {
                role = androidx.compose.ui.semantics.Role.Tab
                this.selected = selected
            }
            .clickable {
                if (tab != activeTab) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(tab)
                }
            },
        shape = shape,
        color = pillBg
    ) {
        Column(
            modifier = Modifier
                .defaultMinSize(minWidth = minWidth, minHeight = minHeight)
                .padding(horizontal = horizontalPadding, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.dockSelectedContent else colors.dockUnselectedContent,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) colors.dockSelectedContent else colors.dockUnselectedContent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MeldFloatingBottomDock(
    activeTab: DockTab,
    openingDriver: MeldOpeningDriver,
    onSelectTab: (DockTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = meldColors
    val density = LocalDensity.current
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(density.fontScale)
    val slide90Px = with(density) { 90.dp.toPx() }
    val dockT = if (!openingDriver.showOverlay) 1f else openingDriver.navDockAnim.value

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = dockT.coerceIn(0f, 1f)
                translationY = (1f - dockT) * slide90Px
            }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        shape = CircleShape,
        color = colors.dockBg,
        border = BorderStroke(2.dp, colors.dockBorder),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MeldNavItems.forEach { (tab, labelRes, icon) ->
                MeldNavTabPill(
                    tab = tab,
                    label = stringResource(labelRes),
                    icon = icon,
                    activeTab = activeTab,
                    onSelectTab = onSelectTab,
                    minWidth = if (largeFont) 64.dp else 76.dp,
                    minHeight = 52.dp,
                    horizontalPadding = if (largeFont) 10.dp else 14.dp,
                    cornerRadius = 999.dp
                )
            }
        }
    }
}

/**
 * Compact vertical navigation rail replacing [MeldFloatingBottomDock] on short landscape viewports
 * and medium/expanded tablet widths so content scrolls unobstructed without overlapping chrome.
 */
@Composable
fun MeldNavigationRail(
    activeTab: DockTab,
    openingDriver: MeldOpeningDriver,
    onSelectTab: (DockTab) -> Unit,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = meldColors
    val density = LocalDensity.current
    val slide90Px = with(density) { 90.dp.toPx() }
    val dockT = if (!openingDriver.showOverlay) 1f else openingDriver.navDockAnim.value

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        contentAlignment = if (compactHeight) Alignment.Center else Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .graphicsLayer {
                    alpha = dockT.coerceIn(0f, 1f)
                    translationX = -(1f - dockT) * slide90Px
                },
            shape = RoundedCornerShape(28.dp),
            color = colors.dockBg,
            border = BorderStroke(2.dp, colors.dockBorder),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MeldNavItems.forEach { (tab, labelRes, icon) ->
                    MeldNavTabPill(
                        tab = tab,
                        label = stringResource(labelRes),
                        icon = icon,
                        activeTab = activeTab,
                        onSelectTab = onSelectTab,
                        minWidth = 62.dp,
                        minHeight = 56.dp,
                        horizontalPadding = 10.dp,
                        cornerRadius = 20.dp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeldChangeFileBottomSheet(
    onDismiss: () -> Unit,
    onBrowseStorage: () -> Unit,
    onPickSample: (SamplePreset) -> Unit
) {
    val colors = meldColors
    val sampleColumns = MeldAdaptiveLayout.sampleColumnsForFontScale(LocalDensity.current.fontScale)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.sheet_pick_file_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            TactileCard(
                backgroundColor = colors.coral,
                cornerRadius = 20.dp,
                onClick = onBrowseStorage,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.8.dp, colors.inkOnAccent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.sheet_browse_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkOnAccent
                        )
                        Text(
                            text = stringResource(R.string.sheet_browse_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkOnAccent.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.sheet_try_sample_label),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )

            SamplePreset.entries.chunked(sampleColumns).forEach { rowPresets ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPresets.forEach { preset ->
                        TactileCard(
                            backgroundColor = colors.surface,
                            cornerRadius = 18.dp,
                            onClick = { onPickSample(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = stringResource(preset.labelRes),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 14.sp,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = stringResource(preset.badgeRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.stageLaserRed
                                )
                            }
                        }
                    }
                    repeat(sampleColumns - rowPresets.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private sealed interface HomeSwapTarget {
    data class QuickSlot(val index: Int) : HomeSwapTarget
    data class GridSlot(val index: Int) : HomeSwapTarget
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MeldCustomizeHomeBottomSheet(
    uiState: MeldUiState,
    onDismiss: () -> Unit,
    onSwapQuickTool: (Int, MeldToolId) -> Unit,
    onMoveQuickTool: (Int, Int) -> Unit,
    onSwapGridTool: (Int, MeldToolId) -> Unit,
    onMoveGridTool: (Int, Int) -> Unit,
    onAddGridTool: (MeldToolId) -> Unit,
    onRemoveGridTool: (MeldToolId) -> Unit,
    onResetDefaults: () -> Unit
) {
    val colors = meldColors
    val context = LocalContext.current
    val ext = uiState.selectedFile?.extension?.lowercase() ?: "pdf"
    val effectiveLayout = remember(uiState.homeLayout, ext) {
        uiState.homeLayout.materializeForEditing(ext, defaultMaxCount = 4)
    }
    var swapTarget by remember { mutableStateOf<HomeSwapTarget?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredCatalog = remember(searchQuery, context) {
        val q = searchQuery.trim().lowercase()
        MeldToolId.entries.filter { tool ->
            q.isEmpty() ||
                context.getString(tool.titleRes).lowercase().contains(q) ||
                context.getString(tool.subtitleRes).lowercase().contains(q) ||
                context.getString(tool.badgeRes).lowercase().contains(q)
        }
    }

    val quickSlotLabels = listOf(
        R.string.home_edit_slot_primary,
        R.string.home_edit_slot_top_right,
        R.string.home_edit_slot_bottom_right
    )
    val quickTintColors = listOf(colors.butter, colors.mint, colors.periwinkle)
    val gridTintColors = listOf(colors.lavender, colors.peach, colors.periwinkle, colors.mint)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("customize_home_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.home_edit_sheet_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.home_edit_sheet_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    swapTarget = null
                                    onResetDefaults()
                                },
                            shape = CircleShape,
                            color = colors.surface,
                            border = BorderStroke(1.5.dp, colors.border)
                        ) {
                            Text(
                                text = stringResource(R.string.home_edit_reset_defaults),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onDismiss() },
                            shape = CircleShape,
                            color = colors.coral,
                            border = BorderStroke(1.5.dp, colors.border)
                        ) {
                            Text(
                                text = stringResource(R.string.home_edit_done),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkOnAccent,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.home_edit_bento_section),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(effectiveLayout.quickTools.size, key = { idx -> "quick_${idx}_${effectiveLayout.quickTools[idx].name}" }) { idx ->
                val tool = effectiveLayout.quickTools[idx]
                val target = HomeSwapTarget.QuickSlot(idx)
                HomeLayoutSlotEditorCard(
                    tool = tool,
                    slotLabel = stringResource(quickSlotLabels.getOrElse(idx) { R.string.home_edit_slot_primary }),
                    accentColor = quickTintColors[idx % quickTintColors.size],
                    isSelectingSwap = swapTarget == target,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < effectiveLayout.quickTools.lastIndex,
                    canRemove = false,
                    onMoveUp = { onMoveQuickTool(idx, -1) },
                    onMoveDown = { onMoveQuickTool(idx, 1) },
                    onToggleSwap = {
                        swapTarget = if (swapTarget == target) null else target
                    },
                    onRemove = {}
                )
            }

            item {
                Text(
                    text = stringResource(
                        R.string.home_edit_grid_section,
                        effectiveLayout.gridTools.size,
                        HomeLayoutConfig.MAX_HOME_GRID_TOOLS
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (effectiveLayout.gridTools.isEmpty()) {
                item {
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = 16.dp,
                        elevationOffset = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.home_edit_grid_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(effectiveLayout.gridTools.size, key = { idx -> "grid_${idx}_${effectiveLayout.gridTools[idx].name}" }) { idx ->
                    val tool = effectiveLayout.gridTools[idx]
                    val target = HomeSwapTarget.GridSlot(idx)
                    HomeLayoutSlotEditorCard(
                        tool = tool,
                        slotLabel = null,
                        accentColor = gridTintColors[idx % gridTintColors.size],
                        isSelectingSwap = swapTarget == target,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < effectiveLayout.gridTools.lastIndex,
                        canRemove = true,
                        onMoveUp = { onMoveGridTool(idx, -1) },
                        onMoveDown = { onMoveGridTool(idx, 1) },
                        onToggleSwap = {
                            swapTarget = if (swapTarget == target) null else target
                        },
                        onRemove = {
                            if (swapTarget == target) swapTarget = null
                            onRemoveGridTool(tool)
                        }
                    )
                }
            }

            item {
                val activeTargetTool = when (val t = swapTarget) {
                    is HomeSwapTarget.QuickSlot -> effectiveLayout.quickTools.getOrNull(t.index)
                    is HomeSwapTarget.GridSlot -> effectiveLayout.gridTools.getOrNull(t.index)
                    null -> null
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text(
                        text = if (activeTargetTool != null) {
                            stringResource(
                                R.string.home_edit_catalog_swap_prompt,
                                stringResource(activeTargetTool.titleRes)
                            )
                        } else {
                            stringResource(R.string.home_edit_catalog_add_prompt)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (activeTargetTool != null) colors.coral else colors.textSecondary
                    )
                    MeldOutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholderText = stringResource(R.string.search_tools_placeholder),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = colors.textPrimary
                                    )
                                }
                            }
                        } else null,
                        cornerRadius = 24.dp,
                        imeAction = ImeAction.Search,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val pinnedOnHome = (effectiveLayout.quickTools + effectiveLayout.gridTools).toSet()
            val gridIsFull = effectiveLayout.gridTools.size >= HomeLayoutConfig.MAX_HOME_GRID_TOOLS
            items(filteredCatalog, key = { it.name }) { tool ->
                val isPinned = tool in pinnedOnHome
                val canClickCatalogRow = swapTarget != null || (!isPinned && !gridIsFull)
                TactileCard(
                    backgroundColor = colors.surface,
                    cornerRadius = 18.dp,
                    elevationOffset = 1.dp,
                    onClick = if (canClickCatalogRow) {
                        {
                            when (val t = swapTarget) {
                                is HomeSwapTarget.QuickSlot -> {
                                    onSwapQuickTool(t.index, tool)
                                    swapTarget = null
                                }
                                is HomeSwapTarget.GridSlot -> {
                                    onSwapGridTool(t.index, tool)
                                    swapTarget = null
                                }
                                null -> {
                                    onAddGridTool(tool)
                                }
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = colors.canvas,
                            border = BorderStroke(1.5.dp, colors.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = iconForTool(tool),
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(tool.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = stringResource(tool.subtitleRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (swapTarget != null) {
                            Surface(
                                shape = CircleShape,
                                color = colors.coral,
                                border = BorderStroke(1.2.dp, colors.border)
                            ) {
                                Text(
                                    text = stringResource(R.string.home_edit_swap),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkOnAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else if (isPinned) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.coral,
                                modifier = Modifier.size(20.dp)
                            )
                        } else if (!gridIsFull) {
                            Surface(
                                shape = CircleShape,
                                color = colors.mint,
                                border = BorderStroke(1.2.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = colors.inkOnAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.home_edit_add),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkOnAccent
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeLayoutSlotEditorCard(
    tool: MeldToolId,
    slotLabel: String?,
    accentColor: Color,
    isSelectingSwap: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleSwap: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = meldColors
    TactileCard(
        backgroundColor = if (isSelectingSwap) colors.coral else colors.surface,
        cornerRadius = 18.dp,
        elevationOffset = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.align(Alignment.CenterVertically)
            ) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = accentColor,
                    border = BorderStroke(1.5.dp, colors.border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = iconForTool(tool),
                            contentDescription = null,
                            tint = colors.inkOnAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Column {
                    if (slotLabel != null) {
                        Text(
                            text = slotLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelectingSwap) colors.inkOnAccent.copy(alpha = 0.85f) else colors.textSecondary
                        )
                    }
                    Text(
                        text = stringResource(tool.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelectingSwap) colors.inkOnAccent else colors.textPrimary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.align(Alignment.CenterVertically)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onToggleSwap() },
                    shape = CircleShape,
                    color = if (isSelectingSwap) colors.surface else colors.butter,
                    border = BorderStroke(1.4.dp, colors.border)
                ) {
                    Text(
                        text = stringResource(if (isSelectingSwap) R.string.home_edit_swapping else R.string.home_edit_swap),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelectingSwap) colors.textPrimary else colors.inkOnAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                if (canMoveUp) {
                    TactileCircleIconButton(
                        icon = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.cd_move_up),
                        onClick = onMoveUp,
                        backgroundColor = colors.surface,
                        size = 34.dp
                    )
                }
                if (canMoveDown) {
                    TactileCircleIconButton(
                        icon = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_move_down),
                        onClick = onMoveDown,
                        backgroundColor = colors.surface,
                        size = 34.dp
                    )
                }
                if (canRemove) {
                    TactileCircleIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_remove_item),
                        onClick = onRemove,
                        backgroundColor = colors.surface,
                        size = 34.dp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeldRecentHistoryBottomSheet(
    recents: List<ConversionResult>,
    onDismiss: () -> Unit,
    onOpenResult: (ConversionResult) -> Unit,
    onShareFile: (File) -> Unit,
    onRemoveRecent: (ConversionResult) -> Unit
) {
    val colors = meldColors
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(LocalDensity.current.fontScale)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recent_history_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.recent_history_sheet_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(
                                R.string.recent_history_sheet_subtitle,
                                ConversionResult.MAX_RECENT_ITEMS
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onDismiss() },
                        shape = CircleShape,
                        color = colors.coral,
                        border = BorderStroke(1.5.dp, colors.border)
                    ) {
                        Text(
                            text = stringResource(R.string.home_edit_done),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkOnAccent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            items(recents, key = { it.outputFile.absolutePath }) { recent ->
                TactileCard(
                    backgroundColor = colors.surface,
                    cornerRadius = 20.dp,
                    onClick = { onOpenResult(recent) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = iconForTool(recent.tool),
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = recent.outputFile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = if (largeFont) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${stringResource(recent.tool.titleRes)} • ${SelectedFileInfo.formatByteCount(recent.outputSizeBytes)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TactileCircleIconButton(
                            icon = Icons.Default.IosShare,
                            contentDescription = stringResource(R.string.cd_share_result),
                            onClick = { onShareFile(recent.outputFile) },
                            backgroundColor = colors.warmSurface,
                            size = 38.dp
                        )
                        TactileCircleIconButton(
                            icon = Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_remove_recent_result),
                            onClick = { onRemoveRecent(recent) },
                            backgroundColor = colors.warmSurface,
                            size = 38.dp
                        )
                    }
                }
            }
        }
    }
}

fun iconForTool(tool: MeldToolId): ImageVector = when (tool) {
    MeldToolId.IMG_TO_JPG,
    MeldToolId.IMG_TO_PNG,
    MeldToolId.IMG_TO_WEBP,
    MeldToolId.IMG_TO_BMP,
    MeldToolId.IMG_TO_TIFF -> Icons.Default.Transform
    MeldToolId.IMG_TO_PDF -> Icons.Default.PictureAsPdf
    MeldToolId.REMOVE_BG -> Icons.Default.AutoAwesome
    MeldToolId.COMPRESS, MeldToolId.COMPRESS_PDF -> Icons.Default.Compress
    MeldToolId.RESIZE_IMAGE -> Icons.Default.AspectRatio
    MeldToolId.COLLAGE -> Icons.Default.Collections
    MeldToolId.STRIP_EXIF -> Icons.Default.HideImage
    MeldToolId.SCAN_QR -> Icons.Default.QrCode2
    MeldToolId.PDF_TO_PNG, MeldToolId.PDF_TO_JPG -> Icons.Default.Image
    MeldToolId.PDF_TO_MD -> Icons.Default.Code
    MeldToolId.PDF_TO_HTML -> Icons.Default.Language
    MeldToolId.PDF_TO_DOCX -> Icons.Default.Description
    MeldToolId.PDF_TO_TXT -> Icons.Default.EditNote
    MeldToolId.HANDOUT -> Icons.Default.GridView
    MeldToolId.LOCK_STAMP -> Icons.Default.Lock
    MeldToolId.REDACT, MeldToolId.STRIP_PDF_META -> Icons.Default.VisibilityOff
    MeldToolId.PDF_EXTRACT -> Icons.Default.ContentCut
    MeldToolId.PDF_MERGE -> Icons.Default.Layers
    MeldToolId.VISUALIZE -> Icons.Default.GraphicEq
    MeldToolId.SPEED_2X -> Icons.Default.FastForward
    MeldToolId.SHEET_TO_PDF -> Icons.Default.PictureAsPdf
    MeldToolId.SHEET_TO_MD, MeldToolId.TABLE_CONVERT -> Icons.Default.TableChart
    MeldToolId.PACK_ZIP -> Icons.Default.Archive
    MeldToolId.PPTX_TO_PDF -> Icons.Default.PictureAsPdf
    MeldToolId.PPTX_TO_PNG, MeldToolId.PPTX_TO_JPG -> Icons.Default.Image
    MeldToolId.PPTX_TO_HTML -> Icons.Default.Language
    MeldToolId.PPTX_TO_DOCX -> Icons.Default.Description
    MeldToolId.PPTX_TO_MD -> Icons.Default.Code
    MeldToolId.PPTX_TO_TXT -> Icons.Default.EditNote
    MeldToolId.PPTX_HANDOUT -> Icons.Default.GridView
    MeldToolId.PPTX_SANITIZE -> Icons.Default.VisibilityOff
}
