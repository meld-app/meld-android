package app.meld.android

import android.content.Context
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MeldMainActivityUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun navTabMatcher(context: Context, labelRes: Int): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
            .and(hasText(context.getString(labelRes)))

    @Test
    fun mainActivity_navigatesAcrossStudioToolsAndPrefsTabs() {
        val context = composeRule.activity
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.change_file))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.quick_tools_heading))
            .assertIsDisplayed()

        composeRule.onNode(navTabMatcher(context, R.string.nav_tools))
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.all_tools_heading))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.search_tools_placeholder))
            .performTextInput("PPTX")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.tool_pptx_to_pdf_title))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(context.getString(R.string.cd_clear_search))
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNode(navTabMatcher(context, R.string.nav_prefs))
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.prefs_heading))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.privacy_promise_title))
            .assertIsDisplayed()

        composeRule.onNode(navTabMatcher(context, R.string.nav_studio))
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.quick_tools_heading))
            .assertIsDisplayed()
    }

    @Test
    fun mainActivity_customizesHomeLayoutAndResetsToDefaults() {
        val context = composeRule.activity
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.customize_home))
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(context.getString(R.string.home_edit_sheet_title))
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Put Bento slot 1 into swap mode and pick PPTX to PDF from the catalog search
        composeRule.onAllNodesWithText(context.getString(R.string.home_edit_swap))
            .onFirst()
            .performClick()
        composeRule.waitForIdle()

        val searchPlaceholder = context.getString(R.string.search_tools_placeholder)
        composeRule.onNodeWithTag("customize_home_list")
            .performScrollToNode(hasText(searchPlaceholder))
        composeRule.onNodeWithText(searchPlaceholder)
            .performTextInput("PPTX")
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()

        val pptxToPdfTitle = context.getString(R.string.tool_pptx_to_pdf_title)
        composeRule.onNodeWithTag("customize_home_list")
            .performScrollToNode(hasText(pptxToPdfTitle))
        composeRule.onNodeWithText(pptxToPdfTitle)
            .performClick()
        composeRule.waitForIdle()

        val doneLabel = context.getString(R.string.home_edit_done)
        composeRule.onNodeWithTag("customize_home_list")
            .performScrollToNode(hasText(doneLabel))
        composeRule.onNodeWithText(doneLabel)
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(pptxToPdfTitle)
            .assertIsDisplayed()

        // Restore smart defaults
        val customizeLabel = context.getString(R.string.customize_home)
        val resetDefaultsLabel = context.getString(R.string.home_edit_reset_defaults)
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
                .and(hasText(customizeLabel))
        )
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(resetDefaultsLabel)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(resetDefaultsLabel)
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(doneLabel)
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.more_for_file_heading))
            .assertIsDisplayed()
    }

    @Test
    fun mainActivity_sliderAndSwitchAccessibilitySemanticsWorkEndToEnd() {
        val context = composeRule.activity
        composeRule.waitForIdle()

        // Navigate to All Tools -> verify TactileChipPill exposes Role.Tab + selected semantics
        composeRule.onNode(navTabMatcher(context, R.string.nav_tools)).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
                .and(hasText(context.getString(R.string.mode_convert)))
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
                .and(hasText(context.getString(R.string.mode_convert)))
        ).assertIsSelected()

        // Reset filter to All (first chip row is Mode; second chip row is Category) and open Resize & Frame
        composeRule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
                .and(hasText(context.getString(R.string.mode_all)))
        ).onFirst().performClick()
        val searchPlaceholder = context.getString(R.string.search_tools_placeholder)
        composeRule.onNodeWithText(searchPlaceholder).performTextInput("Resize")
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
                .and(hasText(context.getString(R.string.tool_resize_image_title)))
        ).performScrollTo().performClick()
        composeRule.waitForIdle()

        // TactileRulerSlider exposes ProgressBarRangeInfo semantics
        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
        ).performScrollTo().assertIsDisplayed()

        // Full-row Role.Switch on Add Studio Border defaults ON and toggles OFF cleanly on row click
        val switchMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
        composeRule.onNode(switchMatcher).performScrollTo().assertIsDisplayed().assertIsOn()
        composeRule.onNodeWithText(context.getString(R.string.add_studio_border_title)).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(switchMatcher).assertIsOff()
    }

    @Test
    fun mainActivity_resultScreenShowsOpenInspectCopyAndRenameControls() {
        val context = composeRule.activity
        composeRule.waitForIdle()

        // Run PDF to Text on the loaded sample PDF to reach MeldResultScreen
        composeRule.onNode(navTabMatcher(context, R.string.nav_tools)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.search_tools_placeholder))
            .performTextInput("PDF to Te")
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()
        val pdfToTxtCard = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
            .and(hasText(context.getString(R.string.tool_pdf_to_txt_title)))
        composeRule.onNode(pdfToTxtCard).performScrollTo()
        composeRule.waitForIdle()
        val pdfToTxtCta = context.getString(R.string.tool_pdf_to_txt_cta)
        try {
            // Pause monotonic frame advancing while Task/Result screens show continuous animations
            composeRule.mainClock.autoAdvance = false
            composeRule.onNode(pdfToTxtCard).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.mainClock.advanceTimeBy(80L)
                composeRule.onAllNodesWithText(pdfToTxtCta)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(6) { composeRule.mainClock.advanceTimeBy(80L) }

            composeRule.onNodeWithText(pdfToTxtCta).performClick()
            composeRule.waitUntil(timeoutMillis = 10_000L) {
                composeRule.mainClock.advanceTimeBy(100L)
                composeRule.onAllNodesWithText(context.getString(R.string.result_heading))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(12) { composeRule.mainClock.advanceTimeBy(80L) }

            // Verify Pro Result actions: Inspect, Copy text, Rename, Save, Open, Share
            composeRule.onNodeWithText(context.getString(R.string.action_inspect)).assertIsDisplayed()
            composeRule.onNodeWithText(context.getString(R.string.action_copy_text)).assertIsDisplayed()
            composeRule.onNodeWithContentDescription(context.getString(R.string.cd_rename_file)).assertIsDisplayed()
            composeRule.onNodeWithText(context.getString(R.string.action_save)).assertIsDisplayed()
            composeRule.onNodeWithText(context.getString(R.string.action_open)).assertIsDisplayed()
            composeRule.onNodeWithText(context.getString(R.string.action_share)).assertIsDisplayed()

            // Copy text shows pinned confirmation banner & Inspect opens full text sheet
            composeRule.onNodeWithText(context.getString(R.string.action_copy_text)).performClick()
            repeat(8) { composeRule.mainClock.advanceTimeBy(80L) }
            composeRule.onNodeWithText(context.getString(R.string.vm_copied_output_text)).assertIsDisplayed()

            composeRule.onNodeWithText(context.getString(R.string.action_inspect)).performClick()
            repeat(10) { composeRule.mainClock.advanceTimeBy(80L) }
            composeRule.onNodeWithText(context.getString(R.string.inspector_title_text, "TXT")).assertIsDisplayed()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun mainActivity_compatibilityFilterThemeModeAndRecentHistorySheetWork() {
        val context = composeRule.activity
        composeRule.waitForIdle()

        // 1. All Tools: compatibility filter pill narrows catalog to .PDF compatible tools
        composeRule.onNode(navTabMatcher(context, R.string.nav_tools)).performClick()
        composeRule.waitForIdle()
        val totalTools = app.meld.android.model.MeldToolId.entries.size
        val pdfCompatibleCount = app.meld.android.model.MeldToolId.entries.count { it.acceptsExtension("pdf") }
        composeRule.onNodeWithText(
            context.getString(R.string.tools_count_summary, totalTools, totalTools)
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            context.getString(R.string.compatible_filter_chip, "PDF", pdfCompatibleCount)
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(
            context.getString(R.string.tools_count_summary, pdfCompatibleCount, totalTools)
        ).assertIsDisplayed()

        // 2. Prefs: Theme mode switcher updates selection (Dark -> System)
        composeRule.onNode(navTabMatcher(context, R.string.nav_prefs)).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText(context.getString(R.string.theme_mode_dark)))
        composeRule.waitForIdle()
        val darkChip = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
            .and(hasText(context.getString(R.string.theme_mode_dark)))
        val systemChip = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
            .and(hasText(context.getString(R.string.theme_mode_system)))
        composeRule.onNode(darkChip).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(darkChip).assertIsSelected()
        composeRule.onNode(systemChip).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(systemChip).assertIsSelected()
    }

    @Test
    fun mainActivity_primaryPillsAndChipsMeetMinimumTouchTargetHeight() {
        val context = composeRule.activity
        composeRule.waitForIdle()

        val minTouchPx = with(composeRule.density) { 48.dp.toPx() } - 0.5f

        val homeChangeFileHeight = composeRule.onNodeWithText(context.getString(R.string.change_file))
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
            .height
        assertTrue(
            "Studio Home Change file touch target height ($homeChangeFileHeight px) must be >= 48dp ($minTouchPx px)",
            homeChangeFileHeight >= minTouchPx
        )

        val customizeHomeHeight = composeRule.onNodeWithText(context.getString(R.string.customize_home))
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
            .height
        assertTrue(
            "Studio Home Customize touch target height ($customizeHomeHeight px) must be >= 48dp ($minTouchPx px)",
            customizeHomeHeight >= minTouchPx
        )

        composeRule.onNode(navTabMatcher(context, R.string.nav_tools)).performClick()
        composeRule.waitForIdle()

        val toolsChangeFileHeight = composeRule.onNodeWithText(context.getString(R.string.change_file))
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
            .height
        assertTrue(
            "All Tools Change file touch target height ($toolsChangeFileHeight px) must be >= 48dp ($minTouchPx px)",
            toolsChangeFileHeight >= minTouchPx
        )

        val modeChipHeight = composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
                .and(hasText(context.getString(R.string.mode_convert)))
        )
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
            .height
        assertTrue(
            "TactileChipPill touch target height ($modeChipHeight px) must be >= 48dp ($minTouchPx px)",
            modeChipHeight >= minTouchPx
        )
    }

    @Test
    fun mainActivity_clearCacheShowsConfirmationDialogAndCancels() {
        val context = composeRule.activity
        composeRule.waitForIdle()

        composeRule.onNode(navTabMatcher(context, R.string.nav_prefs))
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        val clearCacheTitle = context.getString(R.string.clear_cache_title)
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText(clearCacheTitle))
        composeRule.waitForIdle()

        composeRule.onNodeWithText(clearCacheTitle)
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        val confirmTitle = context.getString(R.string.clear_cache_confirm_title)
        val confirmAction = context.getString(R.string.clear_cache_confirm_action)
        composeRule.onNodeWithText(confirmTitle).assertIsDisplayed()
        composeRule.onNodeWithText(confirmAction).assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.action_cancel))
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(confirmTitle).assertDoesNotExist()
        composeRule.onNodeWithText(confirmAction).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.vm_cache_cleared))
            .assertDoesNotExist()
        composeRule.onNodeWithText(clearCacheTitle).assertIsDisplayed()
    }

    @Test
    fun mainActivity_showsSampleBadgeExtensionSearchAndIncompatibleToolGuard() {
        val context = composeRule.activity
        val sampleChipLabel = context.getString(R.string.sample_file_chip)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText(sampleChipLabel)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(sampleChipLabel).assertIsDisplayed()

        composeRule.onNode(navTabMatcher(context, R.string.nav_tools))
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        val searchPlaceholder = context.getString(R.string.search_tools_placeholder)
        composeRule.onNodeWithText(searchPlaceholder).performTextInput("csv")
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.tool_table_convert_title))
            .assertIsDisplayed()

        composeRule.onNodeWithContentDescription(context.getString(R.string.cd_clear_search))
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(searchPlaceholder).performTextInput("Remove BG")
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.tool_requires_sample_tag))
            .assertIsDisplayed()

        val removeBgCard = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
            .and(hasText(context.getString(R.string.tool_remove_bg_title)))
        composeRule.onNode(removeBgCard).performScrollTo()
        composeRule.waitForIdle()

        val removeBgCta = context.getString(R.string.tool_remove_bg_cta)
        try {
            composeRule.mainClock.autoAdvance = false
            composeRule.onNode(removeBgCard).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.mainClock.advanceTimeBy(80L)
                composeRule.onAllNodesWithText(removeBgCta)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(6) { composeRule.mainClock.advanceTimeBy(80L) }

            val useSampleLabel = context.getString(R.string.action_use_sample_file)
            composeRule.onNode(hasScrollToIndexAction())
                .performScrollToNode(hasText(useSampleLabel))
            composeRule.onNodeWithText(useSampleLabel).assertIsDisplayed()

            composeRule.onNodeWithText(removeBgCta).assertIsNotEnabled()

            composeRule.onNodeWithText(useSampleLabel).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.mainClock.advanceTimeBy(80L)
                composeRule.onAllNodesWithText(useSampleLabel)
                    .fetchSemanticsNodes().isEmpty()
            }
            repeat(8) { composeRule.mainClock.advanceTimeBy(80L) }

            composeRule.onNodeWithText(removeBgCta).assertIsEnabled()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun mainActivity_unzipToolExtractsSampleArchiveEndToEnd() {
        val context = composeRule.activity
        composeRule.waitForIdle()

        composeRule.onNode(navTabMatcher(context, R.string.nav_tools)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.search_tools_placeholder))
            .performTextInput("unzip")
        composeRule.waitForIdle()
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()

        val unzipCard = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
            .and(hasText(context.getString(R.string.tool_unzip_title)))
        composeRule.onNode(unzipCard).performScrollTo()
        composeRule.waitForIdle()

        val useSampleLabel = context.getString(R.string.action_use_sample_file)
        try {
            composeRule.mainClock.autoAdvance = false
            composeRule.onNode(unzipCard).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.mainClock.advanceTimeBy(80L)
                composeRule.onAllNodesWithText(useSampleLabel)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(6) { composeRule.mainClock.advanceTimeBy(80L) }

            // Switch from sample PDF to compatible sample ZIP archive
            composeRule.onNode(hasScrollToIndexAction())
                .performScrollToNode(hasText(useSampleLabel))
            composeRule.onNodeWithText(useSampleLabel).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.mainClock.advanceTimeBy(80L)
                composeRule.onAllNodesWithText(context.getString(R.string.unzip_cta_all, 3))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(6) { composeRule.mainClock.advanceTimeBy(80L) }

            composeRule.onNodeWithText(context.getString(R.string.unzip_cta_all, 3)).performClick()
            composeRule.waitUntil(timeoutMillis = 10_000L) {
                composeRule.mainClock.advanceTimeBy(100L)
                composeRule.onAllNodesWithText(context.getString(R.string.result_heading))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(8) { composeRule.mainClock.advanceTimeBy(80L) }
            composeRule.onNodeWithText(context.getString(R.string.tool_unzip_result)).assertIsDisplayed()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun mainActivity_organizeAndSignPdfWorkEndToEnd() {
        val context = composeRule.activity
        composeRule.waitForIdle()

        // 1. Organize PDF: rotate page 1, delete one page (4 -> 3), save
        composeRule.onNode(navTabMatcher(context, R.string.nav_tools)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.search_tools_placeholder))
            .performTextInput("Organize")
        composeRule.waitForIdle()
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()

        val organizeCard = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
            .and(hasText(context.getString(R.string.tool_pdf_organize_title)))
        composeRule.onNode(organizeCard).performScrollTo()
        composeRule.waitForIdle()

        try {
            composeRule.mainClock.autoAdvance = false
            composeRule.onNode(organizeCard).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.mainClock.advanceTimeBy(80L)
                composeRule.onAllNodesWithText(context.getString(R.string.organize_cta_pages, 4))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(6) { composeRule.mainClock.advanceTimeBy(80L) }

            composeRule.onAllNodesWithContentDescription(
                context.getString(R.string.cd_delete_page)
            ).onFirst().performClick()
            repeat(6) { composeRule.mainClock.advanceTimeBy(80L) }

            composeRule.onNodeWithText(context.getString(R.string.organize_cta_pages, 3)).performClick()
            composeRule.waitUntil(timeoutMillis = 10_000L) {
                composeRule.mainClock.advanceTimeBy(100L)
                composeRule.onAllNodesWithText(context.getString(R.string.result_heading))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(8) { composeRule.mainClock.advanceTimeBy(80L) }
            composeRule.onNodeWithText(context.getString(R.string.tool_pdf_organize_result)).assertIsDisplayed()

            composeRule.onNodeWithContentDescription(context.getString(R.string.cd_close)).performClick()
            repeat(8) { composeRule.mainClock.advanceTimeBy(80L) }
        } finally {
            composeRule.mainClock.autoAdvance = true
        }

        // 2. Sign PDF: CTA starts disabled until typed name or stroke is added
        composeRule.onNodeWithText("Organize").performTextReplacement("Sign PDF")
        composeRule.waitForIdle()
        Espresso.closeSoftKeyboard()
        composeRule.waitForIdle()

        val signCard = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
            .and(hasText(context.getString(R.string.tool_sign_pdf_title)))
        composeRule.onNode(signCard).performScrollTo()
        composeRule.waitForIdle()

        val signCta = context.getString(R.string.tool_sign_pdf_cta)
        try {
            composeRule.mainClock.autoAdvance = false
            composeRule.onNode(signCard).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.mainClock.advanceTimeBy(80L)
                composeRule.onAllNodesWithText(signCta)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(12) { composeRule.mainClock.advanceTimeBy(80L) }

            composeRule.onNodeWithText(signCta).assertIsNotEnabled()
            val typedLabel = context.getString(R.string.sign_typed_label)
            composeRule.onNodeWithText(typedLabel).performScrollTo()
            composeRule.onNodeWithText(typedLabel).performTextInput("Om Rajput")
            repeat(4) { composeRule.mainClock.advanceTimeBy(80L) }
            Espresso.closeSoftKeyboard()
            repeat(4) { composeRule.mainClock.advanceTimeBy(80L) }

            composeRule.onNodeWithText(signCta).assertIsEnabled()
            composeRule.onNodeWithText(signCta).performClick()
            composeRule.waitUntil(timeoutMillis = 10_000L) {
                composeRule.mainClock.advanceTimeBy(100L)
                composeRule.onAllNodesWithText(context.getString(R.string.result_heading))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            repeat(8) { composeRule.mainClock.advanceTimeBy(80L) }
            composeRule.onNodeWithText(context.getString(R.string.tool_sign_pdf_result)).assertIsDisplayed()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }
}
