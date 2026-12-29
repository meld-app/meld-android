package app.meld.android.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.meld.android.R
import app.meld.android.model.ConversionResult
import app.meld.android.model.MeldToolId
import app.meld.android.model.SelectedFileInfo
import app.meld.android.model.bidiIsolate
import app.meld.android.model.middleEllipsize
import app.meld.android.ui.MeldAdaptiveLayout
import app.meld.android.ui.MeldUiState
import app.meld.android.ui.components.MeldOpeningDriver
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.components.WorkingDocumentIllustration
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.meldColors
import app.meld.android.ui.theme.meldSharedToolBounds
import java.io.File
import java.util.Calendar
import kotlin.math.hypot

@Composable
internal fun SampleFileBadge(
    modifier: Modifier = Modifier,
    borderColor: Color = meldColors.border
) {
    val colors = meldColors
    Surface(
        shape = CircleShape,
        color = colors.chipSelectedBg,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.sample_file_chip),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = colors.chipSelectedContent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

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

    val context = androidx.compose.ui.platform.LocalContext.current
    var userName by remember { androidx.compose.runtime.mutableStateOf(loadUserName(context)) }
    var editName by remember { androidx.compose.runtime.mutableStateOf(false) }
    val name = userName.orEmpty()
    val personalGreeting = if (name.isEmpty()) greeting else "${greeting.removeSuffix(".")}, $name."
    if (editName || (userName == null && !openingDriver.showOverlay)) {
        NameDialog(current = name) {
            saveUserName(context, it)
            userName = it
            editName = false
        }
    }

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
                val brandReplayLabel = stringResource(R.string.replay_intro_title)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            openingDriver.brandTarget = coords.boundsInRoot()
                        }
                        .graphicsLayer {
                            alpha = if (!openingDriver.showOverlay || openingDriver.dockToHome.value >= 0.96f) 1f else 0f
                        }
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .semantics { contentDescription = brandReplayLabel }
                        .clickable(role = Role.Button) { onReplayIntro() }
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
                    text = personalGreeting,
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.meldEnter(0).clickable { editName = true }.graphicsLayer {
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
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.working_on_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.inkOnAccent.copy(alpha = 0.85f),
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                if (uiState.isSelectedFileSample && file != null) {
                                    SampleFileBadge(
                                        borderColor = colors.inkOnAccent,
                                        modifier = Modifier.align(Alignment.CenterVertically)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = file?.cleanTitle?.middleEllipsize(44)?.bidiIsolate()
                                    ?: stringResource(R.string.default_lecture_deck),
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
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) { onOpenChangeFile() },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.quick_tools_heading),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .semantics { heading() }
                    )
                    FlowRow(
                        modifier = Modifier.align(Alignment.CenterVertically),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { onOpenCustomizeHome() },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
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
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) { onSeeAllTools() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.all_tools_count, MeldToolId.entries.size),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    textDecoration = TextDecoration.Underline
                                ),
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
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
                            color = colors.textPrimary,
                            modifier = Modifier.semantics { heading() }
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
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.recent_outputs_heading),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .semantics { heading() }
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) { onOpenRecentHistory() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.recent_outputs_view_all, uiState.recentResults.size),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                            )
                        }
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
                                            recent.outputFile.extension.uppercase().ifBlank {
                                                stringResource(R.string.stage_badge_file)
                                            }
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
                    color = colors.inkOnAccent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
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

