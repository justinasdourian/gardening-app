package com.gardeningapp.ui.yard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_bed_removed
import com.gardeningapp.shared.resources.message_crop_cleared
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class YardScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var addBedClicks = 0
    private var addConfirms = 0
    private val resizes = mutableListOf<Pair<Int, Int>>()

    @Test
    fun `leaving the screen drops its message, so it doesn't show again`() {
        var isShown by mutableStateOf(true)
        var dismissals = 0
        // The clock is stepped by hand, so the snackbar can't time out and dismiss the message by itself.
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            GardenTheme {
                if (isShown) {
                    YardScreen(
                        state = YardPreviewData.state.copy(
                            message = Message(Res.string.message_crop_cleared, listOf("Garlic")),
                        ),
                        onMessageDismiss = { dismissals++ },
                        editCallbacks = BedEditCallbacks.None,
                        plantingCallbacks = PlantingMapCallbacks.None,
                        overlayCallbacks = YardOverlayCallbacks.None,
                        sheetCallbacks = PlantingCallbacks.None,
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(0, dismissals)

        composeRule.runOnUiThread { isShown = false }
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }

        assertEquals(1, dismissals)
    }

    private val clearedMessage = Message(Res.string.message_crop_cleared, listOf("Garlic"))

    private fun bounds(text: String) = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    @Test
    fun `a toast sits above the edit tray`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 2), message = clearedMessage))

        val toast = bounds("Garlic cleared.")
        assertTrue(toast.bottom <= composeRule.onNodeWithText("Rotate").getUnclippedBoundsInRoot().top)
    }

    @Test
    // Real text widths; the default mode measures every character as one pixel.
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a toast leaves the fit all button uncovered`() {
        // Long enough to fill the toast's width, so the text's right edge stands for the toast's.
        val message =
            Message(Res.string.message_bed_removed, listOf("The very long raised bed along the back fence by the shed"))
        showYard(YardPreviewData.state.copy(message = message))

        val toast = bounds("The very long raised bed along the back fence by the shed removed.")
        val fitAll = composeRule.onNodeWithContentDescription("Fit all beds").getUnclippedBoundsInRoot()
        assertTrue(toast.right <= fitAll.left || toast.top >= fitAll.bottom)
    }

    private fun showYard(state: YardUiState = YardPreviewData.state) {
        composeRule.setContent {
            GardenTheme {
                YardScreen(
                    state = state,
                    onMessageDismiss = {},
                    editCallbacks = BedEditCallbacks.None.copy(
                        onStartAdding = { addBedClicks++ },
                        onConfirmAdding = { addConfirms++ },
                        onResizeAdding = { width, length -> resizes += width to length },
                    ),
                    plantingCallbacks = PlantingMapCallbacks.None,
                    overlayCallbacks = YardOverlayCallbacks.None,
                    sheetCallbacks = PlantingCallbacks.None,
                )
            }
        }
    }

    @Test
    fun `an empty yard invites the first bed`() {
        showYard(YardUiState(isLoaded = true, today = YardPreviewData.today))

        composeRule.onNodeWithText("Start your garden").assertIsDisplayed()
        composeRule.onNodeWithText("No beds yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add your first bed").performClick()
        assertEquals(1, addBedClicks)
    }

    @Test
    fun `a yard that hasn't loaded yet doesn't claim to be empty`() {
        showYard(YardUiState(today = YardPreviewData.today))

        composeRule.onNodeWithText("Start your garden").assertDoesNotExist()
    }

    @Test
    fun `the summary counts beds, planted and planned plantings`() {
        showYard()

        composeRule.onNodeWithText("3 beds · 8 planted · 1 planned").assertIsDisplayed()
    }

    @Test
    fun `every bed can be found by its name, size and crop count`() {
        showYard()

        composeRule.onNodeWithContentDescription("Garlic bed, 4 by 8 feet, 7 plantings").assertExists()
        composeRule.onNodeWithContentDescription("Herbs, 2 by 6 feet, 2 plantings").assertExists()
        composeRule.onNodeWithContentDescription("Bed 3, 3 by 3 feet, 0 plantings").assertExists()
    }

    private val adding = YardMode.Adding(BedPlacement(40, 40), rowCount = 8, columnCount = 4, name = "Bed 4")

    @Test
    @Config(qualifiers = "w400dp-h900dp")
    fun `adding a bed shows a panel with the sizes and an Add button that names the bed`() {
        showYard(YardPreviewData.state.copy(mode = adding))

        composeRule.onNodeWithText("Add a bed").assertIsDisplayed()
        composeRule.onNodeWithText("Add Bed 4 here").assertIsEnabled()
        composeRule.onNodeWithText("Beds can’t overlap", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Add Bed 4 here").performClick()
        assertEquals(1, addConfirms)
    }

    @Test
    fun `an outline over another bed turns Add off and says why`() {
        val over = adding.copy(placement = YardPreviewData.beds.first().placement)

        showYard(YardPreviewData.state.copy(mode = over))

        composeRule.onNodeWithText("Add Bed 4 here").assertIsNotEnabled()
        composeRule.onNodeWithText("Beds can’t overlap", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the size steppers resize the outline`() {
        showYard(YardPreviewData.state.copy(mode = adding))

        composeRule.onNodeWithContentDescription("Wider").performClick()

        assertEquals(listOf(5 to 8), resizes)
    }

    @Test
    fun `dragging on the add a bed card leaves the map where it is`() {
        showYard(YardPreviewData.state.copy(mode = adding))
        val bed = composeRule.onNodeWithContentDescription("Garlic bed, 4 by 8 feet, 7 plantings")
        val before = bed.getUnclippedBoundsInRoot()

        composeRule.onNodeWithText("Add a bed").performTouchInput { swipe(center, center + Offset(60f, -80f)) }
        composeRule.onNodeWithContentDescription("Wider").performTouchInput {
            swipe(center, center + Offset(60f, -80f))
        }

        assertEquals(before, bed.getUnclippedBoundsInRoot())
    }

    @Test
    fun `the garden has no add button, only fit all`() {
        showYard()

        composeRule.onNodeWithText("Add bed").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Zoom in").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Fit all beds").assertIsDisplayed()
    }

    @Test
    fun `editing a bed shows its tray, and offers Done`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 1)))

        composeRule.onNodeWithText("Edit bed").assertIsDisplayed()
        composeRule.onNodeWithText("Garlic bed").assertIsDisplayed()
        composeRule.onNodeWithText("4 × 8 ft · 6 planted · 1 planned").assertIsDisplayed()
        composeRule.onNodeWithText("Rotate").assertIsDisplayed()
        composeRule.onNodeWithText("Rename").assertIsDisplayed()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
    }

    @Test
    fun `an empty bed says so in the tray`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 3)))

        composeRule.onNodeWithText("3 × 3 ft · Nothing planted yet").assertIsDisplayed()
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
            "It will come off your map. Everything you grew in it will stay in History.\nYou can’t undo this.",
        ).assertIsDisplayed()
    }

    @Test
    fun `the remove dialog says a bed with no history is deleted`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.RemoveBed(bedId = 3, hasHistory = false)))

        composeRule.onNodeWithText(
            "Nothing has grown in this bed yet, so it will be deleted.\nYou can’t undo this.",
        ).assertIsDisplayed()
    }

    @Test
    fun `the blocked dialog counts crops, planned ones included, and offers to show them`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.RemoveBlocked(bedId = 1)))

        composeRule.onNodeWithText("Clear Garlic bed first").assertIsDisplayed()
        composeRule.onNodeWithText(
            "7 plantings are still growing or planned. Clear each one, then try again.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Show plantings").assertIsDisplayed()
    }

    @Test
    fun `the banner counts the plantings left to clear`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Highlight(bedId = 1)))

        composeRule.onNodeWithText("Clear 7 more plantings in Garlic bed to remove it.").assertIsDisplayed()
        composeRule.onNodeWithText("Remove").assertDoesNotExist()
    }

    @Test
    fun `the banner offers Remove once the bed is empty`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Highlight(bedId = 3)))

        composeRule.onNodeWithText("Bed 3 is empty.").assertIsDisplayed()
        composeRule.onNodeWithText("Remove").assertIsDisplayed()
    }

    @Test
    fun `a full yard dialog says how many beds fit`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.YardFull))

        composeRule.onNodeWithText("Your garden is full").assertIsDisplayed()
        composeRule.onNodeWithText("Your garden holds up to 20 beds. Remove one to add another.").assertIsDisplayed()
    }

    @Test
    fun `the rename dialog asks for a name`() {
        val state = YardPreviewData.state.copy(
            mode = YardMode.Editing(bedId = 1),
            overlay = Overlay.RenameBed(bedId = 1, name = "Garlic bed"),
        )

        showYard(state)

        composeRule.onNodeWithText("Rename bed").assertIsDisplayed()
        composeRule.onNodeWithText("Pick a name you’ll recognize, such as Back fence.").assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w375dp-h667dp", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `the Add button stays on screen on a small phone at the largest text`() {
        showYard(YardPreviewData.state.copy(mode = adding))

        composeRule.onNodeWithText("Add Bed 4 here").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w375dp-h520dp", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a card short of room drops its title and shows the sizes whole`() {
        showYard(YardPreviewData.state.copy(mode = adding))

        composeRule.onNodeWithText("Add a bed").assertIsNotDisplayed()
        val card = composeRule.onNodeWithText("Add Bed 4 here").getUnclippedBoundsInRoot()
        val wider = composeRule.onNodeWithContentDescription("Wider").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(wider.bottom <= card.top, "the steppers end at ${wider.bottom}, under the button at ${card.top}")
    }
}
