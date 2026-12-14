package com.gardeningapp.ui.yard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.R
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.theme.GardenTheme
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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
                            message = YardMessage(R.string.message_crop_cleared, "Garlic"),
                        ),
                        onSquareClick = {},
                        onMessageDismiss = { dismissals++ },
                        editCallbacks = BedEditCallbacks.None,
                        overlayCallbacks = YardOverlayCallbacks.None,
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

    private val clearedMessage = YardMessage(R.string.message_crop_cleared, "Garlic")

    private fun bounds(text: String) = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    @Test
    fun `a toast sits above the edit tray`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 2), message = clearedMessage))

        val toast = bounds("Garlic cleared. Find it in History.")
        assertTrue(toast.bottom <= composeRule.onNodeWithText("Rotate").getUnclippedBoundsInRoot().top)
    }

    @Test
    // Real text widths; the default mode measures every character as one pixel.
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a toast leaves the fit all button uncovered`() {
        // Long enough to fill the toast's width, so the text's right edge stands for the toast's.
        val message = YardMessage(R.string.message_bed_archived, "The long bed along the back fence")
        showYard(YardPreviewData.state.copy(message = message))

        val toast = bounds("The long bed along the back fence removed. What you grew there is still in History.")
        val fitAll = composeRule.onNodeWithContentDescription("Fit all beds").getUnclippedBoundsInRoot()
        assertTrue(toast.right <= fitAll.left || toast.top >= fitAll.bottom)
    }

    private fun showPlantingForm(plantedDate: LocalDate) {
        val form = PlantingForm(Square(1, 1, 1), editingPlantingId = null, plantedDate = plantedDate)
        showYard(YardPreviewData.state.copy(overlay = Overlay.Form(form)))
    }

    private fun showYard(state: YardUiState = YardPreviewData.state) {
        composeRule.setContent {
            GardenTheme {
                YardScreen(
                    state = state,
                    onSquareClick = {},
                    onMessageDismiss = {},
                    editCallbacks = BedEditCallbacks.None.copy(
                        onStartAdding = { addBedClicks++ },
                        onConfirmAdding = { addConfirms++ },
                        onResizeAdding = { width, length -> resizes += width to length },
                    ),
                    overlayCallbacks = YardOverlayCallbacks.None,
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
    fun `the summary counts beds, planted squares and planned squares`() {
        showYard()

        composeRule.onNodeWithText("3 beds · 8 planted · 1 planned").assertIsDisplayed()
    }

    @Test
    fun `every bed can be found by its name, size and crop count`() {
        showYard()

        composeRule.onNodeWithContentDescription("Garlic bed, 4 by 8 feet, 7 crops").assertExists()
        composeRule.onNodeWithContentDescription("Herbs, 2 by 6 feet, 2 crops").assertExists()
        composeRule.onNodeWithContentDescription("Bed 3, 3 by 3 feet, 0 crops").assertExists()
    }

    @Test
    fun `the clear sheet asks when the crop came out and for notes`() {
        val state = YardPreviewData.state.copy(
            overlay = Overlay.Clear(
                Square(1, 0, 0),
                YardPreviewData.today,
                YardPreviewData.today,
                notes = "Small bulbs",
            ),
        )

        showYard(state)

        composeRule.onNodeWithText("When did the garlic come out?", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Notes (optional)").assertIsDisplayed()
        composeRule.onNodeWithText("Small bulbs").assertIsDisplayed()
        composeRule.onNodeWithText("Dec 5, 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Today · 46 days in the ground").assertIsDisplayed()
    }

    @Test
    fun `clearing a planned crop cancels the plan without asking for a date`() {
        val state = YardPreviewData.state.copy(
            overlay = Overlay.Clear(
                Square(1, 7, 0),
                LocalDate.of(2027, 2, 15),
                LocalDate.of(2027, 2, 15),
                isCancelingPlan = true,
            ),
        )

        showYard(state)

        composeRule.onNodeWithText("Cancel this plan?").assertIsDisplayed()
        composeRule.onNodeWithText("The peas planned for Feb 15, 2027", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Came out").assertDoesNotExist()
    }

    @Test
    fun `a planted square says how long ago it went in`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.Details(Square(1, 0, 0))))

        composeRule.onNodeWithText("Planted ", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("46 days ago").assertIsDisplayed()
        composeRule.onNodeWithText("Clear spot").assertExists()
    }

    @Test
    fun `a square without notes offers to add them`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.Details(Square(1, 0, 0))))

        composeRule.onNodeWithText("Add notes").assertExists()
    }

    @Test
    fun `a square with notes shows them and offers to edit`() {
        val withNotes = YardPreviewData.state.copy(
            plantings = YardPreviewData.state.plantings.mapValues { (_, squares) ->
                squares.mapValues { (_, planting) -> planting.copy(notes = "Tiny bulbs, plant earlier") }
            },
            overlay = Overlay.Details(Square(1, 0, 0)),
        )

        showYard(withNotes)

        composeRule.onNodeWithText("Tiny bulbs, plant earlier").assertExists()
        composeRule.onNodeWithText("Edit notes").assertExists()
    }

    @Test
    fun `a planned square says how soon it goes in and offers to cancel the plan`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.Details(Square(1, 7, 0))))

        composeRule.onNodeWithText("Planned for ", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("In 72 days").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel plan").assertExists()
    }

    @Test
    fun `the planting form says how long ago a past date was`() {
        showPlantingForm(plantedDate = YardPreviewData.today.minusDays(4))

        composeRule.onNodeWithText("What’s planted here?").assertIsDisplayed()
        composeRule.onNodeWithText("4 days ago").assertIsDisplayed()
    }

    @Test
    fun `the planting form calls the day before today yesterday`() {
        showPlantingForm(plantedDate = YardPreviewData.today.minusDays(1))

        composeRule.onNodeWithText("Yesterday").assertIsDisplayed()
    }

    @Test
    fun `the planting form says how far off a planned date is`() {
        showPlantingForm(plantedDate = YardPreviewData.today.plusDays(21))

        composeRule.onNodeWithText("Planned · in 21 days").assertIsDisplayed()
    }

    private val adding = YardMode.Adding(BedPlacement(40, 40), rowCount = 8, columnCount = 4, name = "Bed 4")

    @Test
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
            "It will come off your map. Everything you grew in it will stay in History. You can’t undo this.",
        ).assertIsDisplayed()
    }

    @Test
    fun `the remove dialog says a bed with no history is deleted`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.RemoveBed(bedId = 3, hasHistory = false)))

        composeRule.onNodeWithText(
            "Nothing has grown in this bed yet, so it will be deleted. You can’t undo this.",
        ).assertIsDisplayed()
    }

    @Test
    fun `the blocked dialog counts crops, planned ones included, and offers to show them`() {
        showYard(YardPreviewData.state.copy(overlay = Overlay.RemoveBlocked(bedId = 1)))

        composeRule.onNodeWithText("Clear Garlic bed first").assertIsDisplayed()
        composeRule.onNodeWithText(
            "7 spots still have something growing or planned. Clear each one, then try again.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Show spots").assertIsDisplayed()
    }

    @Test
    fun `the banner counts the squares left to clear`() {
        showYard(YardPreviewData.state.copy(mode = YardMode.Highlight(bedId = 1)))

        composeRule.onNodeWithText("Clear 7 more spots in Garlic bed to remove it.").assertIsDisplayed()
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
}
