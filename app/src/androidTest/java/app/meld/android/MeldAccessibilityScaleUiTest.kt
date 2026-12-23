package app.meld.android

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.meld.android.model.ConversionResult
import app.meld.android.model.MeldToolId
import app.meld.android.model.SelectedFileInfo
import app.meld.android.ui.MeldUiState
import app.meld.android.ui.components.MeldOpeningDriver
import app.meld.android.ui.screens.MeldAllToolsScreen
import app.meld.android.ui.screens.MeldResultScreen
import app.meld.android.ui.screens.MeldSettingsScreen
import app.meld.android.ui.screens.MeldStudioHomeScreen
import app.meld.android.ui.theme.MeldTheme
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class MeldAccessibilityScaleUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var tempDir: File
    private lateinit var dummyPdf: File
    private lateinit var dummyTxt: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = File(context.cacheDir, "meld_a11y_scale_${System.nanoTime()}").apply {
            mkdirs()
        }
        dummyPdf = File(tempDir, "MELD_Lecture_Deck_4Pages.pdf").apply {
            writeText("%PDF-1.4\n% MELD dummy test fixture\n")
        }
        dummyTxt = File(tempDir, "lecture_notes.txt").apply {
            writeText("MELD offline accessibility scale fixture")
        }
    }

    @After
    fun tearDown() {
        composeRule.mainClock.autoAdvance = true
        if (::tempDir.isInitialized) {
            tempDir.deleteRecursively()
        }
    }

    private fun sampleUiState(): MeldUiState {
        val selected = SelectedFileInfo(
            file = dummyPdf,
            displayName = dummyPdf.name,
            extension = "pdf",
            sizeBytes = 24_576L,
            pageCount = 4
        )
        val recent = ConversionResult(
            tool = MeldToolId.PDF_TO_TXT,
            outputFile = dummyTxt,
            inputSizeBytes = 24_576L,
            outputSizeBytes = dummyTxt.length(),
            summary = "Extracted 4 pages cleanly",
            durationMs = 42L
        )
        return MeldUiState(
            selectedFile = selected,
            recentResults = listOf(recent),
            cachedStorageBytes = 4096L
        )
    }

    private fun assertNodesDoNotOverlap(
        first: SemanticsNodeInteraction,
        second: SemanticsNodeInteraction,
        label: String
    ) {
        val b1 = first.fetchSemanticsNode().boundsInRoot
        val b2 = second.fetchSemanticsNode().boundsInRoot
        val horizontalOverlap = minOf(b1.right, b2.right) - maxOf(b1.left, b2.left)
        val verticalOverlap = minOf(b1.bottom, b2.bottom) - maxOf(b1.top, b2.top)
        assertFalse(
            "$label overlapped at 200% font scale: $b1 vs $b2",
            horizontalOverlap > 0.5f && verticalOverlap > 0.5f
        )
    }

    @Test
    fun studioHomeScreen_at200PercentFontScale_rendersHeadingsBadgesAndButtonsWithoutOverlap() {
        val uiState = sampleUiState()
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)
            ) {
                MeldTheme(darkTheme = false) {
                    val driver = remember { MeldOpeningDriver(initiallyVisible = false) }
                    MeldStudioHomeScreen(
                        uiState = uiState,
                        openingDriver = driver,
                        onReplayIntro = {},
                        onOpenChangeFile = {},
                        onOpenCustomizeHome = {},
                        onOpenRecentHistory = {},
                        onOpenTask = {},
                        onSeeAllTools = {},
                        onOpenResult = {},
                        onShareFile = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val brandNode = composeRule.onNodeWithText(context.getString(R.string.brand_wordmark))
            .assertIsDisplayed()
        val offlineBadgeNode = composeRule.onNodeWithText(context.getString(R.string.works_offline))
            .assertIsDisplayed()
        assertNodesDoNotOverlap(brandNode, offlineBadgeNode, "Home brand wordmark vs Works offline badge")

        val workingOnNode = composeRule.onNodeWithText(context.getString(R.string.working_on_label))
            .assertIsDisplayed()
        val changeFileNode = composeRule.onNodeWithText(context.getString(R.string.change_file))
            .assertIsDisplayed()
        assertNodesDoNotOverlap(workingOnNode, changeFileNode, "Home WORKING ON label vs Change file button")

        val quickHeading = context.getString(R.string.quick_tools_heading)
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText(quickHeading))
        val quickHeadingNode = composeRule.onNodeWithText(quickHeading).assertIsDisplayed()
        val customizeLabel = context.getString(R.string.customize_home)
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText(customizeLabel))
        val customizeNode = composeRule.onNodeWithText(customizeLabel).assertIsDisplayed()
        val allToolsLabel = context.getString(R.string.all_tools_count, MeldToolId.entries.size)
        val allToolsNode = composeRule.onNodeWithText(allToolsLabel).assertIsDisplayed()
        assertNodesDoNotOverlap(quickHeadingNode, customizeNode, "Quick tools heading vs Customize button")
        assertNodesDoNotOverlap(customizeNode, allToolsNode, "Customize button vs All tools link")

        val recentHeading = context.getString(R.string.recent_outputs_heading)
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText(recentHeading))
        composeRule.onNodeWithText(recentHeading).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.recent_outputs_view_all, 1))
            .assertIsDisplayed()
    }

    @Test
    fun allToolsScreen_at200PercentFontScale_rendersHeadingsFilterChipsBadgesAndCardsWithoutOverlap() {
        val uiState = sampleUiState()
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)
            ) {
                MeldTheme(darkTheme = false) {
                    MeldAllToolsScreen(
                        uiState = uiState,
                        onSelectMode = {},
                        onSelectCategory = {},
                        onToggleCompatibleOnly = {},
                        onSearchChange = {},
                        onOpenTask = {},
                        onOpenChangeFile = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val headingNode = composeRule.onNodeWithText(context.getString(R.string.all_tools_heading))
            .assertIsDisplayed()
        val changeFileNode = composeRule.onNodeWithText(context.getString(R.string.change_file))
            .assertIsDisplayed()
        assertNodesDoNotOverlap(headingNode, changeFileNode, "All Tools heading vs Change file pill")

        val pdfCompatibleCount = MeldToolId.entries.count { it.acceptsExtension("pdf") }
        val compatChipText = context.getString(R.string.compatible_filter_chip, "PDF", pdfCompatibleCount)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(compatChipText))
        val compatChipNode = composeRule.onNodeWithText(compatChipText).assertIsDisplayed()
        val modeConvertText = context.getString(R.string.mode_convert)
        val modeConvertNode = composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
                .and(hasText(modeConvertText))
        ).assertIsDisplayed()
        assertNodesDoNotOverlap(compatChipNode, modeConvertNode, "Compatible filter chip vs Convert mode chip")

        val totalTools = MeldToolId.entries.size
        val summaryText = context.getString(R.string.tools_count_summary, totalTools, totalTools)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(summaryText))
        composeRule.onNodeWithText(summaryText).assertIsDisplayed()

        val firstToolTitle = context.getString(MeldToolId.IMG_TO_JPG.titleRes)
        val firstToolBadge = context.getString(MeldToolId.IMG_TO_JPG.badgeRes)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(firstToolTitle))
        val toolTitleNode = composeRule.onNodeWithText(firstToolTitle, useUnmergedTree = true)
            .assertIsDisplayed()
        val toolBadgeNode = composeRule.onNodeWithText(firstToolBadge, useUnmergedTree = true)
            .assertIsDisplayed()
        assertNodesDoNotOverlap(toolTitleNode, toolBadgeNode, "Tool card title vs badge")
    }

    @Test
    fun settingsScreen_at200PercentFontScale_rendersSectionsActionsAndChipsWithoutOverlap() {
        val uiState = sampleUiState()
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)
            ) {
                MeldTheme(darkTheme = false) {
                    MeldSettingsScreen(
                        uiState = uiState,
                        onToggleAutoDownloads = {},
                        onUpdateDefaultHandout = {},
                        onUpdateThemeMode = {},
                        onReplayIntro = {},
                        onOpenCustomizeHome = {},
                        onClearCache = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val prefsHeadingNode = composeRule.onNodeWithText(context.getString(R.string.prefs_heading))
            .assertIsDisplayed()
        val privacyNode = composeRule.onNodeWithText(context.getString(R.string.privacy_promise_title))
            .assertIsDisplayed()
        assertNodesDoNotOverlap(prefsHeadingNode, privacyNode, "Prefs heading vs privacy promise card")

        val clearCacheTitle = context.getString(R.string.clear_cache_title)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(clearCacheTitle))
        val clearCacheNode = composeRule.onNodeWithText(clearCacheTitle).assertIsDisplayed()
        assertNodesDoNotOverlap(privacyNode, clearCacheNode, "Privacy card vs Clear cache card")

        val themeTitle = context.getString(R.string.theme_mode_title)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(themeTitle))
        composeRule.onNodeWithText(themeTitle).assertIsDisplayed()

        val darkChip = composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
                .and(hasText(context.getString(R.string.theme_mode_dark)))
        ).assertIsDisplayed()
        val systemChip = composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
                .and(hasText(context.getString(R.string.theme_mode_system)))
        ).assertIsDisplayed()
        assertNodesDoNotOverlap(systemChip, darkChip, "Theme mode System chip vs Dark chip")

        val aboutTitle = context.getString(R.string.about_version_title, BuildConfig.VERSION_NAME)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(aboutTitle))
        composeRule.onNodeWithText(aboutTitle).assertIsDisplayed()
    }

    @Test
    fun resultScreen_at200PercentFontScale_rendersHeadingsUtilitiesAndActionButtonsWithoutOverlap() {
        val result = ConversionResult(
            tool = MeldToolId.PDF_TO_TXT,
            outputFile = dummyTxt,
            inputSizeBytes = 24_576L,
            outputSizeBytes = dummyTxt.length(),
            summary = "Extracted 4 pages of searchable text",
            durationMs = 35L
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)
            ) {
                MeldTheme(darkTheme = false) {
                    MeldResultScreen(
                        result = result,
                        bannerMessage = null,
                        onClose = {},
                        onContinueTool = {},
                        onSaveToDownloads = {},
                        onShare = {}
                    )
                }
            }
        }
        repeat(10) { composeRule.mainClock.advanceTimeBy(80L) }

        composeRule.onNodeWithText(context.getString(R.string.result_heading)).assertIsDisplayed()

        val headlineText = context.getString(MeldToolId.PDF_TO_TXT.resultHeadlineRes)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(headlineText))
        composeRule.onNodeWithText(headlineText).assertIsDisplayed()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(dummyTxt.name))
        composeRule.onNodeWithText(dummyTxt.name).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.cd_rename_file))
            .assertIsDisplayed()

        val inspectText = context.getString(R.string.action_inspect)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(inspectText))
        val inspectNode = composeRule.onNodeWithText(inspectText).assertIsDisplayed()
        val copyText = context.getString(R.string.action_copy_text)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(copyText))
        val copyNode = composeRule.onNodeWithText(copyText).assertIsDisplayed()
        assertNodesDoNotOverlap(inspectNode, copyNode, "Result Inspect button vs Copy text button")

        val saveNode = composeRule.onNodeWithText(context.getString(R.string.action_save))
            .assertIsDisplayed()
        val openNode = composeRule.onNodeWithText(context.getString(R.string.action_open))
            .assertIsDisplayed()
        val shareNode = composeRule.onNodeWithText(context.getString(R.string.action_share))
            .assertIsDisplayed()
        assertNodesDoNotOverlap(saveNode, openNode, "Result Save button vs Open button")
        assertNodesDoNotOverlap(openNode, shareNode, "Result Open button vs Share button")
    }
}
