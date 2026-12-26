package app.meld.android.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import app.meld.android.model.ConversionResult
import app.meld.android.model.MeldCategory
import app.meld.android.model.MeldMode
import app.meld.android.model.MeldThemeMode
import app.meld.android.model.MeldToolId
import app.meld.android.model.PdfOrganizePageSpec
import app.meld.android.model.RedactionRect
import app.meld.android.model.SignaturePlacement
import app.meld.android.model.SignatureStroke
import app.meld.android.ui.components.MeldOpeningDriver
import app.meld.android.ui.components.MeldOpeningOverlay
import app.meld.android.ui.screens.MeldAllToolsScreen
import app.meld.android.ui.screens.MeldChangeFileBottomSheet
import app.meld.android.ui.screens.MeldCustomizeHomeBottomSheet
import app.meld.android.ui.screens.MeldFloatingBottomDock
import app.meld.android.ui.screens.MeldNavigationRail
import app.meld.android.ui.screens.MeldRecentHistoryBottomSheet
import app.meld.android.ui.screens.MeldResultScreen
import app.meld.android.ui.screens.MeldSettingsScreen
import app.meld.android.ui.screens.MeldStudioHomeScreen
import app.meld.android.ui.screens.MeldTaskScreen
import app.meld.android.ui.theme.LocalMeldRouteAnimScope
import app.meld.android.ui.theme.LocalMeldSharedScope
import app.meld.android.ui.theme.MeldMotion
import app.meld.android.ui.theme.meldColors
import app.meld.android.ui.theme.rememberReduceMotion
import java.io.File

/**
 * Immutable holder for all user-triggered callbacks surfaced by [MeldAppRoot].
 */
@Immutable
data class MeldActions(
    // Navigation & overlays
    val onSelectTab: (DockTab) -> Unit = {},
    val onOpenTask: (MeldToolId) -> Unit = {},
    val onOpenResult: (ConversionResult) -> Unit = {},
    val onNavigateHome: () -> Unit = {},
    val onSetFileSheetVisible: (Boolean) -> Unit = {},
    val onSetCustomizeHomeSheetVisible: (Boolean) -> Unit = {},
    val onSetRecentHistorySheetVisible: (Boolean) -> Unit = {},
    val onClearBanner: () -> Unit = {},
    val onShowBanner: (String, Boolean) -> Unit = { _, _ -> },

    // Home customization & recents
    val onRemoveRecentResult: (ConversionResult) -> Unit = {},
    val onSwapHomeQuickTool: (Int, MeldToolId) -> Unit = { _, _ -> },
    val onMoveHomeQuickTool: (Int, Int) -> Unit = { _, _ -> },
    val onSwapHomeGridTool: (Int, MeldToolId) -> Unit = { _, _ -> },
    val onMoveHomeGridTool: (Int, Int) -> Unit = { _, _ -> },
    val onAddHomeGridTool: (MeldToolId) -> Unit = {},
    val onRemoveHomeGridTool: (MeldToolId) -> Unit = {},
    val onResetHomeLayout: () -> Unit = {},

    // Active file & batch queue
    val onPickExternalFile: () -> Unit = {},
    val onPickBatchFiles: (MeldToolId) -> Unit = {},
    val onAddBatchSample: (MeldToolId) -> Unit = {},
    val onAddBatchRecent: (MeldToolId, ConversionResult) -> Unit = { _, _ -> },
    val onDuplicateBatchItem: (MeldToolId, Int) -> Unit = { _, _ -> },
    val onMoveBatchItem: (Int, Int) -> Unit = { _, _ -> },
    val onRemoveBatchItem: (Int) -> Unit = {},
    val onLoadSample: (SamplePreset) -> Unit = {},
    val onLoadCompatibleSample: (MeldToolId) -> Unit = {},

    // Catalog filters & execution
    val onSelectMode: (MeldMode) -> Unit = {},
    val onSelectCategory: (MeldCategory) -> Unit = {},
    val onToggleCompatibleOnly: (Boolean) -> Unit = {},
    val onSearchChange: (String) -> Unit = {},
    val onRunTool: (MeldToolId) -> Unit = {},
    val onCancelProcessing: () -> Unit = {},

    // Result actions
    val onContinueTool: (ConversionResult, MeldToolId) -> Unit = { _, _ -> },
    val onSaveToDownloads: (File) -> Unit = {},
    val onOpenExternal: (File) -> Unit = {},
    val onRenameResult: (ConversionResult, String) -> Unit = { _, _ -> },
    val onShareResult: (File) -> Unit = {},

    // Tool options
    val onUpdateTargetKb: (Int) -> Unit = {},
    val onUpdateResizePercent: (Int) -> Unit = {},
    val onToggleStudioFrame: (Boolean) -> Unit = {},
    val onUpdateStampText: (String) -> Unit = {},
    val onUpdateStampPassword: (String) -> Unit = {},
    val onUpdateHandoutMode: (Int) -> Unit = {},
    val onUpdateQrPayload: (String) -> Unit = {},
    val onUpdatePageRange: (Int, Int) -> Unit = { _, _ -> },
    val onUpdatePdfImageScope: (Boolean, Int) -> Unit = { _, _ -> },
    val onUpdatePptxImageScope: (Boolean, Int) -> Unit = { _, _ -> },
    val onUpdateChromaTolerance: (Int) -> Unit = {},
    val onUpdateSelectedZipEntry: (String?) -> Unit = {},
    val onExtractZipEntry: (File, String) -> Unit = { _, _ -> },
    val onUpdateOrganizePages: (List<PdfOrganizePageSpec>) -> Unit = {},
    val onUpdateSignature: (List<SignatureStroke>, String, Int, Boolean, SignaturePlacement) -> Unit = { _, _, _, _, _ -> },
    val onUpdateRedactScope: (Int, Boolean) -> Unit = { _, _ -> },
    val onUpdateRedactionZones: (List<RedactionRect>) -> Unit = {},

    // Settings
    val onToggleAutoDownloads: (Boolean) -> Unit = {},
    val onUpdateThemeMode: (MeldThemeMode) -> Unit = {},
    val onClearCache: () -> Unit = {}
)

@Composable
fun MeldAppRoot(
    uiState: MeldUiState,
    actions: MeldActions = MeldActions()
) {
    val context = LocalContext.current
    val reduceMotion = rememberReduceMotion()
    // Play opening choreography automatically on first launch only; subsequent launches go straight to Studio.
    val hasSeenOpening = remember(context) {
        context.getSharedPreferences("meld_prefs", Context.MODE_PRIVATE)
            .getBoolean("has_seen_opening_choreography", false)
    }
    val openingDriver = remember(hasSeenOpening, reduceMotion) {
        MeldOpeningDriver(initiallyVisible = !hasSeenOpening && !reduceMotion)
    }
    var replaySeed by remember { mutableIntStateOf(0) }
    var coldPlayedInSession by remember { mutableIntStateOf(0) }

    LaunchedEffect(replaySeed, reduceMotion) {
        val isReplay = replaySeed > 0
        val alreadySeen = hasSeenOpening || coldPlayedInSession > 0
        if (!isReplay && !alreadySeen) {
            coldPlayedInSession++
            context.getSharedPreferences("meld_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("has_seen_opening_choreography", true)
                .apply()
        }
        openingDriver.playSequence(
            isColdStart = !isReplay,
            reduceMotion = reduceMotion,
            skipToRest = !isReplay && alreadySeen
        )
    }

    val replayOpening: () -> Unit = {
        actions.onSelectTab(DockTab.STUDIO)
        actions.onNavigateHome()
        replaySeed++
    }

    // Handle Android system back button inside Task & Result sub-screens
    BackHandler(enabled = uiState.route != MeldScreenRoute.Home) {
        actions.onNavigateHome()
    }

    val colors = meldColors
    val fontScale = LocalDensity.current.fontScale

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.canvas
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
        ) {
            val adaptiveSpec = remember(maxWidth, maxHeight, fontScale) {
                MeldAdaptiveLayout.specForWindow(maxWidth.value, maxHeight.value, fontScale)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = adaptiveSpec.containerMaxWidth)
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        openingDriver.rootOrigin = coords.positionInRoot()
                    }
            ) {
                @OptIn(ExperimentalSharedTransitionApi::class)
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalMeldSharedScope provides this) {
                        AnimatedContent(
                            targetState = uiState.route,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(110)) togetherWith fadeOut(tween(90))
                                } else {
                                    when {
                                        targetState is MeldScreenRoute.Task && initialState is MeldScreenRoute.Home -> {
                                            fadeIn(tween(MeldMotion.UI_MS, easing = MeldMotion.EaseOut)) togetherWith
                                                fadeOut(tween(MeldMotion.EXIT_MS, easing = MeldMotion.EaseOut))
                                        }
                                        targetState is MeldScreenRoute.Result -> {
                                            (slideInVertically(MeldMotion.popSpring()) { it / 6 } +
                                                scaleIn(initialScale = 0.94f, animationSpec = tween(MeldMotion.UI_MS, easing = MeldMotion.EaseOut)) +
                                                fadeIn(tween(MeldMotion.UI_MS))) togetherWith fadeOut(tween(MeldMotion.EXIT_MS))
                                        }
                                        targetState is MeldScreenRoute.Home -> {
                                            fadeIn(tween(MeldMotion.UI_MS, easing = MeldMotion.EaseOut)) togetherWith
                                                fadeOut(tween(MeldMotion.EXIT_MS, easing = MeldMotion.EaseOut))
                                        }
                                        else -> {
                                            (slideInHorizontally(tween(MeldMotion.UI_MS, easing = MeldMotion.EaseOut)) { it / 4 } +
                                                fadeIn(tween(MeldMotion.UI_MS))) togetherWith
                                                (slideOutHorizontally(tween(MeldMotion.EXIT_MS)) { -it / 5 } +
                                                    fadeOut(tween(MeldMotion.EXIT_MS)))
                                        }
                                    }
                                }
                            },
                            label = "MeldScreenTransition"
                        ) { route ->
                            val routeAnimScope = this
                            when (route) {
                                MeldScreenRoute.Home -> {
                                    if (adaptiveSpec.useNavigationRail) {
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            MeldNavigationRail(
                                                activeTab = uiState.activeTab,
                                                openingDriver = openingDriver,
                                                onSelectTab = actions.onSelectTab,
                                                compactHeight = adaptiveSpec.isCompactHeight
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight(),
                                                contentAlignment = Alignment.TopCenter
                                            ) {
                                                MeldHomeTabContent(
                                                    uiState = uiState,
                                                    reduceMotion = reduceMotion,
                                                    openingDriver = openingDriver,
                                                    routeAnimScope = routeAnimScope,
                                                    adaptiveSpec = adaptiveSpec,
                                                    replayOpening = replayOpening,
                                                    actions = actions,
                                                    modifier = Modifier
                                                        .widthIn(max = adaptiveSpec.contentMaxWidth)
                                                        .fillMaxSize()
                                                )
                                            }
                                        }
                                    } else {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            MeldHomeTabContent(
                                                uiState = uiState,
                                                reduceMotion = reduceMotion,
                                                openingDriver = openingDriver,
                                                routeAnimScope = routeAnimScope,
                                                adaptiveSpec = adaptiveSpec,
                                                replayOpening = replayOpening,
                                                actions = actions,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            MeldFloatingBottomDock(
                                                activeTab = uiState.activeTab,
                                                openingDriver = openingDriver,
                                                onSelectTab = actions.onSelectTab,
                                                modifier = Modifier.align(Alignment.BottomCenter)
                                            )
                                        }
                                    }
                                }

                                is MeldScreenRoute.Task -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .widthIn(max = 680.dp)
                                                .fillMaxSize()
                                        ) {
                                            CompositionLocalProvider(LocalMeldRouteAnimScope provides routeAnimScope) {
                                                MeldTaskScreen(
                                                    tool = route.tool,
                                                    uiState = uiState,
                                                    onBack = actions.onNavigateHome,
                                                    onRunTool = { actions.onRunTool(route.tool) },
                                                    onCancelProcessing = actions.onCancelProcessing,
                                                    onDismissBanner = actions.onClearBanner,
                                                    onOpenChangeFile = { actions.onSetFileSheetVisible(true) },
                                                    onPickBatchFiles = { actions.onPickBatchFiles(route.tool) },
                                                    onAddBatchSample = { actions.onAddBatchSample(route.tool) },
                                                    onAddBatchRecent = { conv -> actions.onAddBatchRecent(route.tool, conv) },
                                                    onDuplicateBatchItem = { idx -> actions.onDuplicateBatchItem(route.tool, idx) },
                                                    onMoveBatchItem = actions.onMoveBatchItem,
                                                    onRemoveBatchItem = actions.onRemoveBatchItem,
                                                    onUpdateTargetKb = actions.onUpdateTargetKb,
                                                    onUpdateResizePercent = actions.onUpdateResizePercent,
                                                    onToggleStudioFrame = actions.onToggleStudioFrame,
                                                    onUpdateStampText = actions.onUpdateStampText,
                                                    onUpdateStampPassword = actions.onUpdateStampPassword,
                                                    onUpdateHandoutMode = actions.onUpdateHandoutMode,
                                                    onUpdateQrPayload = actions.onUpdateQrPayload,
                                                    onUpdatePageRange = actions.onUpdatePageRange,
                                                    onUpdatePdfImageScope = actions.onUpdatePdfImageScope,
                                                    onUpdatePptxImageScope = actions.onUpdatePptxImageScope,
                                                    onUpdateChromaTolerance = actions.onUpdateChromaTolerance,
                                                    onUpdateSelectedZipEntry = actions.onUpdateSelectedZipEntry,
                                                    onUpdateOrganizePages = actions.onUpdateOrganizePages,
                                                    onUpdateSignature = actions.onUpdateSignature,
                                                    onUpdateRedactScope = actions.onUpdateRedactScope,
                                                    onUpdateRedactionZones = actions.onUpdateRedactionZones,
                                                    onUseSampleForTool = { actions.onLoadCompatibleSample(route.tool) }
                                                )
                                            }
                                        }
                                    }
                                }

                                is MeldScreenRoute.Result -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .widthIn(max = 680.dp)
                                                .fillMaxSize()
                                        ) {
                                            MeldResultScreen(
                                                result = route.conversion,
                                                bannerMessage = uiState.bannerMessage,
                                                isBannerError = uiState.isBannerError,
                                                onClose = actions.onNavigateHome,
                                                onDismissBanner = actions.onClearBanner,
                                                onContinueTool = { nextTool -> actions.onContinueTool(route.conversion, nextTool) },
                                                onSaveToDownloads = actions.onSaveToDownloads,
                                                onExtractZipEntry = actions.onExtractZipEntry,
                                                onOpenExternal = actions.onOpenExternal,
                                                onRenameResult = { newBase -> actions.onRenameResult(route.conversion, newBase) },
                                                onShowBanner = actions.onShowBanner,
                                                onShare = actions.onShareResult
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Signature Opening Animation Overlay (shown on Studio launch & Replay)
                if (uiState.route == MeldScreenRoute.Home && uiState.activeTab == DockTab.STUDIO) {
                    MeldOpeningOverlay(driver = openingDriver)
                }

                if (uiState.showFileSheet) {
                    MeldChangeFileBottomSheet(
                        onDismiss = { actions.onSetFileSheetVisible(false) },
                        onBrowseStorage = actions.onPickExternalFile,
                        onPickSample = actions.onLoadSample
                    )
                }

                if (uiState.showCustomizeHomeSheet) {
                    MeldCustomizeHomeBottomSheet(
                        uiState = uiState,
                        onDismiss = { actions.onSetCustomizeHomeSheetVisible(false) },
                        onSwapQuickTool = actions.onSwapHomeQuickTool,
                        onMoveQuickTool = actions.onMoveHomeQuickTool,
                        onSwapGridTool = actions.onSwapHomeGridTool,
                        onMoveGridTool = actions.onMoveHomeGridTool,
                        onAddGridTool = actions.onAddHomeGridTool,
                        onRemoveGridTool = actions.onRemoveHomeGridTool,
                        onResetDefaults = actions.onResetHomeLayout
                    )
                }

                if (uiState.showRecentHistorySheet) {
                    MeldRecentHistoryBottomSheet(
                        recents = uiState.recentResults,
                        onDismiss = { actions.onSetRecentHistorySheetVisible(false) },
                        onOpenResult = { recent ->
                            actions.onSetRecentHistorySheetVisible(false)
                            actions.onOpenResult(recent)
                        },
                        onShareFile = actions.onShareResult,
                        onRemoveRecent = actions.onRemoveRecentResult
                    )
                }

                if (uiState.route == MeldScreenRoute.Home && uiState.bannerMessage != null && !openingDriver.showOverlay) {
                    LaunchedEffect(uiState.bannerMessage) {
                        kotlinx.coroutines.delay(2800L)
                        actions.onClearBanner()
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp, start = 20.dp, end = 20.dp)
                            .clickable { actions.onClearBanner() },
                        shape = CircleShape,
                        color = if (uiState.isBannerError) colors.error else colors.bannerBg,
                        shadowElevation = 6.dp
                    ) {
                        Text(
                            text = uiState.bannerMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.isBannerError) colors.onError else colors.bannerContent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MeldHomeTabContent(
    uiState: MeldUiState,
    reduceMotion: Boolean,
    openingDriver: MeldOpeningDriver,
    routeAnimScope: androidx.compose.animation.AnimatedVisibilityScope,
    adaptiveSpec: MeldAdaptiveSpec,
    replayOpening: () -> Unit,
    actions: MeldActions,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = uiState.activeTab,
        modifier = modifier,
        transitionSpec = {
            // Peer navigation: cross-fade only, no directional slide between tabs
            if (reduceMotion) {
                fadeIn(tween(80)) togetherWith fadeOut(tween(60))
            } else {
                fadeIn(tween(150, easing = MeldMotion.EaseOut)) togetherWith
                    fadeOut(tween(110, easing = MeldMotion.EaseOut))
            }
        },
        label = "MeldDockTabTransition"
    ) { tab ->
        CompositionLocalProvider(
            LocalMeldRouteAnimScope provides if (tab == uiState.activeTab) routeAnimScope else null
        ) {
            when (tab) {
                DockTab.STUDIO -> {
                    MeldStudioHomeScreen(
                        uiState = uiState,
                        openingDriver = openingDriver,
                        onReplayIntro = replayOpening,
                        onOpenChangeFile = { actions.onSetFileSheetVisible(true) },
                        onOpenCustomizeHome = { actions.onSetCustomizeHomeSheetVisible(true) },
                        onOpenRecentHistory = { actions.onSetRecentHistorySheetVisible(true) },
                        onOpenTask = actions.onOpenTask,
                        onSeeAllTools = { actions.onSelectTab(DockTab.ALL_TOOLS) },
                        onOpenResult = actions.onOpenResult,
                        onShareFile = actions.onShareResult,
                        contentStartPadding = adaptiveSpec.listStartPadding,
                        contentBottomPadding = adaptiveSpec.listBottomPadding
                    )
                }
                DockTab.ALL_TOOLS -> {
                    MeldAllToolsScreen(
                        uiState = uiState,
                        onSelectMode = actions.onSelectMode,
                        onSelectCategory = actions.onSelectCategory,
                        onToggleCompatibleOnly = actions.onToggleCompatibleOnly,
                        onSearchChange = actions.onSearchChange,
                        onOpenTask = actions.onOpenTask,
                        onOpenChangeFile = { actions.onSetFileSheetVisible(true) },
                        contentStartPadding = adaptiveSpec.listStartPadding,
                        contentBottomPadding = adaptiveSpec.listBottomPadding
                    )
                }
                DockTab.SETTINGS -> {
                    MeldSettingsScreen(
                        uiState = uiState,
                        onToggleAutoDownloads = actions.onToggleAutoDownloads,
                        onUpdateDefaultHandout = actions.onUpdateHandoutMode,
                        onUpdateThemeMode = actions.onUpdateThemeMode,
                        onReplayIntro = replayOpening,
                        onOpenCustomizeHome = { actions.onSetCustomizeHomeSheetVisible(true) },
                        onClearCache = actions.onClearCache,
                        contentStartPadding = adaptiveSpec.listStartPadding,
                        contentBottomPadding = adaptiveSpec.listBottomPadding
                    )
                }
            }
        }
    }
}
