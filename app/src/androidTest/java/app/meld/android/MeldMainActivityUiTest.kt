package app.meld.android

import android.content.Context
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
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
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(context.getString(R.string.home_edit_sheet_title))
            .assertIsDisplayed()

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
        composeRule.onNodeWithText(context.getString(R.string.customize_home))
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.home_edit_reset_defaults))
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
        composeRule.waitForIdle()
        composeRule.onNodeWithText(context.getString(R.string.tool_resize_image_title)).performClick()
        composeRule.waitForIdle()

        // TactileRulerSlider exposes ProgressBarRangeInfo semantics
        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
        ).assertIsDisplayed()

        // Full-row Role.Switch on Add Studio Border defaults ON and toggles OFF cleanly on row click
        val switchMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
        composeRule.onNode(switchMatcher).assertIsDisplayed().assertIsOn()
        composeRule.onNodeWithText(context.getString(R.string.add_studio_border_title)).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(switchMatcher).assertIsOff()
    }
}
