package com.gardeningapp.ui.yard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class YardScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var addBedClicks = 0

    private fun showYard(state: YardUiState = YardPreviewData.state) {
        composeRule.setContent {
            GardenTheme {
                YardScreen(
                    state = state,
                    onSquareClick = {},
                    onAddBedClick = { addBedClicks++ },
                    onMessageDismiss = {},
                    editCallbacks = BedEditCallbacks.None,
                    overlayCallbacks = YardOverlayCallbacks.None,
                )
            }
        }
    }

    @Test
    fun `an empty yard invites the first bed`() {
        showYard(YardUiState(isLoaded = true, today = YardPreviewData.today))

        composeRule.onNodeWithText("Start your yard").assertIsDisplayed()
        composeRule.onNodeWithText("No beds yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add your first bed").performClick()
        assertEquals(1, addBedClicks)
    }

    @Test
    fun `a yard that hasn't loaded yet doesn't claim to be empty`() {
        showYard(YardUiState(today = YardPreviewData.today))

        composeRule.onNodeWithText("Start your yard").assertDoesNotExist()
    }

    @Test
    fun `the summary counts beds, planted squares and planned squares`() {
        showYard()

        composeRule.onNodeWithText("3 beds · 8 squares planted · 1 planned").assertIsDisplayed()
    }

    @Test
    fun `every bed can be found by its name, size and crop count`() {
        showYard()

        composeRule.onNodeWithContentDescription("Garlic bed, 4 by 8 feet, 7 crops").assertExists()
        composeRule.onNodeWithContentDescription("Herbs, 2 by 6 feet, 2 crops").assertExists()
        composeRule.onNodeWithContentDescription("Bed 3, 3 by 3 feet, 0 crops").assertExists()
    }

    @Test
    fun `the add bed button asks to add a bed`() {
        showYard()

        composeRule.onNodeWithText("Add bed", useUnmergedTree = true).performClick()

        assertEquals(1, addBedClicks)
    }

    @Test
    fun `the zoom controls are labeled`() {
        showYard()

        composeRule.onNodeWithContentDescription("Zoom in").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Zoom out").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Fit all beds").assertIsDisplayed()
    }

    @Test
    fun `the clear dialog asks when the crop came out`() {
        val state = YardPreviewData.state.copy(
            overlay = Overlay.Clear(Square(1, 0, 0), YardPreviewData.today, YardPreviewData.today),
        )

        showYard(state)

        composeRule.onNodeWithText("When did the garlic come out?", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Dec 5, 2026").assertIsDisplayed()
    }

    @Test
    fun `the add bed sheet shows the name and size`() {
        val state = YardPreviewData.state.copy(overlay = Overlay.AddBed(AddBedForm(name = "Bed 4")))

        showYard(state)

        composeRule.onNodeWithText("Add a bed").assertIsDisplayed()
        composeRule.onNodeWithText("4 × 8 ft · 32 squares").assertIsDisplayed()
    }

    @Test
    fun `editing a bed shows its tray, hides the add button and offers Done`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 1)))

        composeRule.onNodeWithText("Edit bed").assertIsDisplayed()
        composeRule.onNodeWithText("Garlic bed").assertIsDisplayed()
        composeRule.onNodeWithText("4 × 8 ft · 6 of 32 squares planted · 1 planned").assertIsDisplayed()
        composeRule.onNodeWithText("Rotate").assertIsDisplayed()
        composeRule.onNodeWithText("Rename").assertIsDisplayed()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
        composeRule.onNodeWithText("Add bed").assertDoesNotExist()
    }

    @Test
    fun `an empty bed says so in the tray`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 3)))

        composeRule.onNodeWithText("3 × 3 ft · Empty").assertIsDisplayed()
    }

    @Test
    fun `the tray offers to remove the bed`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 3)))

        composeRule.onNodeWithText("Remove").assertIsDisplayed()
    }

    @Test
    fun `the remove dialog says history is kept for a bed that had crops`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.RemoveBed(bedId = 3, hasHistory = true)))

        composeRule.onNodeWithText("Remove Bed 3?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "It leaves your yard map. Its planting history is kept for later. You can't undo this.",
        ).assertIsDisplayed()
    }

    @Test
    fun `the remove dialog says a bed with no history is deleted`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.RemoveBed(bedId = 3, hasHistory = false)))

        composeRule.onNodeWithText(
            "Nothing was ever planted here, so it will be deleted. You can't undo this.",
        ).assertIsDisplayed()
    }

    @Test
    fun `the blocked dialog counts crops, planned ones included, and offers to show them`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.RemoveBlocked(bedId = 1)))

        composeRule.onNodeWithText("Clear Garlic bed first").assertIsDisplayed()
        composeRule.onNodeWithText(
            "7 squares still have a crop, including 1 planned. Clear each one, then remove the bed.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Show squares").assertIsDisplayed()
    }

    @Test
    fun `the banner counts the squares left to clear`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Highlight(bedId = 1)))

        composeRule.onNodeWithText("7 squares in Garlic bed to clear before removing.").assertIsDisplayed()
        composeRule.onNodeWithText("Remove").assertDoesNotExist()
    }

    @Test
    fun `the banner offers Remove once the bed is empty`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Highlight(bedId = 3)))

        composeRule.onNodeWithText("Bed 3 is empty. You can remove it now.").assertIsDisplayed()
        composeRule.onNodeWithText("Remove").assertIsDisplayed()
    }

    @Test
    fun `a full yard dialog says how many beds fit`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.YardFull))

        composeRule.onNodeWithText("Your yard is full").assertIsDisplayed()
        composeRule.onNodeWithText("A yard holds up to 20 beds. Remove a bed to add another.").assertIsDisplayed()
    }

    @Test
    fun `the rename dialog asks for a name`() {
        val state = YardPreviewData.state.copy(
            mode = YardMode.Editing(bedId = 1),
            overlay = Overlay.RenameBed(bedId = 1, name = "Garlic bed"),
        )

        showYard(state)

        composeRule.onNodeWithText("Rename bed").assertIsDisplayed()
        composeRule.onNodeWithText("Use a name you will recognize on the map.").assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsDisplayed()
    }
}
