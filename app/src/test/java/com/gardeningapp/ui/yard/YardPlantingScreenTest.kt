package com.gardeningapp.ui.yard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.data.BedArea
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The planting trays and sheets over the map. */
@RunWith(RobolectricTestRunner::class)
class YardPlantingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val bed = YardPreviewData.beds.first()
    private val plantings = YardPreviewData.state.plantings.getValue(bed.id)
    private val garlic = plantings.first { it.cropName == "Garlic" }
    private val peas = plantings.first { it.cropName == "Peas" }
    private var closes = 0
    private var nexts = 0

    private fun show(mode: YardMode = YardMode.Garden, overlay: PlantingOverlay = PlantingOverlay.None) {
        showState(YardPreviewData.state.copy(mode = mode, plantingOverlay = overlay))
    }

    private fun showState(state: YardUiState) {
        composeRule.setContent {
            GardenTheme {
                YardScreen(
                    state = state,
                    onMessageDismiss = {},
                    editCallbacks = BedEditCallbacks.None,
                    plantingCallbacks = PlantingMapCallbacks(
                        onTapGround = { _, _, _, _ -> },
                        onSelect = {},
                        onDeselect = { closes++ },
                        onResize = { _, _ -> },
                        onResizeNew = {},
                        onMove = { _, _, _ -> },
                        onMoveNew = { _, _ -> },
                        onDropBlocked = {},
                        onMoveToBed = {},
                        onAddFirstOpen = {},
                        onNudge = {},
                        onNext = { nexts++ },
                        onDetailsClick = {},
                        onClearClick = {},
                    ),
                    overlayCallbacks = YardOverlayCallbacks.None,
                    sheetCallbacks = PlantingCallbacks.None,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun select(plantingId: Long, overlay: PlantingOverlay = PlantingOverlay.None) =
        show(YardMode.PlantingSelected(plantingId), overlay)

    @Test
    fun `the new planting tray says where and how big, with Cancel and Next`() {
        show(YardMode.NewPlanting(bed.id, BedArea.foot(5, 1)))

        composeRule.onNodeWithText("New planting").assertIsDisplayed()
        composeRule.onNodeWithText("Garlic bed · 12 × 12 in").assertIsDisplayed()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(1 to 1, nexts to closes)
    }

    @Test
    fun `the tray says what is selected, when it went in and how big it is`() {
        select(garlic.id)

        composeRule.onNodeWithText("Garlic · Music").assertIsDisplayed()
        composeRule.onNodeWithText("Planted Oct 20 · 1 plant").assertIsDisplayed()
        composeRule.onNodeWithText("12 × 12 in").assertIsDisplayed()
        composeRule.onNodeWithText("Details").assertIsDisplayed()
        composeRule.onNodeWithText("Clear").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        assertEquals(1, closes)
    }

    @Test
    fun `a tray hides the fit all button`() {
        select(garlic.id)

        composeRule.onNodeWithContentDescription("Fit all beds").assertDoesNotExist()
    }

    @Test
    fun `a planned planting offers to cancel the plan`() {
        select(peas.id)

        composeRule.onNodeWithText("Planned to plant Feb 15, 2027 · 1 plant").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel plan").assertIsDisplayed()
    }

    @Test
    fun `there is no tray until a planting is selected`() {
        show()

        composeRule.onNodeWithText("Details").assertDoesNotExist()
    }

    @Test
    fun `the planting form asks what is going in`() {
        val form = PlantingForm(
            bed.id,
            bed.name,
            BedArea.foot(5, 1),
            editingPlantingId = null,
            plantedDate = YardPreviewData.today,
        )

        show(YardMode.NewPlanting(bed.id, form.area), PlantingOverlay.Form(form))

        composeRule.onNodeWithText("What’s going in here?").assertIsDisplayed()
    }

    @Test
    fun `a new planting low in the yard is panned clear of the form`() {
        val form = PlantingForm(
            bed.id,
            bed.name,
            BedArea.foot(7, 1),
            editingPlantingId = null,
            plantedDate = YardPreviewData.today,
        )

        show(YardMode.NewPlanting(bed.id, form.area), PlantingOverlay.Form(form))

        val map = composeRule.onNodeWithTag(YARD_MAP_TAG).fetchSemanticsNode().boundsInRoot
        val readout = composeRule.onNodeWithText("12 × 12 in").fetchSemanticsNode().boundsInRoot
        // The form covers the lower two thirds, so the readout and the planting under it sit well above that.
        assertTrue(readout.bottom < map.top + map.height * 0.25f, "readout at $readout in $map")
    }

    @Test
    fun `the details sheet says how long ago a planting went in`() {
        select(garlic.id, PlantingOverlay.Details(garlic.id))

        composeRule.onNodeWithText("46 days ago").assertIsDisplayed()
        composeRule.onNodeWithText("Clear planting").assertExists()
    }

    @Test
    fun `the clear sheet asks when the crop came out and for notes`() {
        val clear = PlantingOverlay.Clear(
            garlic.id,
            YardPreviewData.today,
            YardPreviewData.today,
            notes = "Small bulbs",
        )

        select(garlic.id, clear)

        composeRule.onNodeWithText("When did the garlic come out?", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Small bulbs").assertIsDisplayed()
        composeRule.onNodeWithText("Today · 46 days in the ground").assertIsDisplayed()
    }

    @Test
    fun `clearing a planned crop cancels the plan without asking for a date`() {
        val clear = PlantingOverlay.Clear(peas.id, peas.plantedDate, peas.plantedDate, isCancelingPlan = true)

        select(peas.id, clear)

        composeRule.onNodeWithText("Cancel this plan?").assertIsDisplayed()
        composeRule.onNodeWithText("Came out").assertDoesNotExist()
    }

    @Test
    fun `sizes in a turned bed are width first as drawn on the map`() {
        val turned = YardPreviewData.beds[1]
        val planting = garlic.copy(bedId = turned.id, area = BedArea(0, 0, 96, 192))
        val state = YardPreviewData.state.copy(
            plantings = mapOf(turned.id to listOf(planting)),
            mode = YardMode.PlantingSelected(planting.id),
        )

        showState(state)

        composeRule.onNodeWithText("24 × 12 in").assertIsDisplayed()
    }

    @Test
    fun `a new planting in a turned bed reads width first in its readout and tray`() {
        val turned = YardPreviewData.beds[1]

        showState(YardPreviewData.state.copy(mode = YardMode.NewPlanting(turned.id, BedArea(0, 0, 96, 192))))

        composeRule.onNodeWithText("24 × 12 in").assertIsDisplayed()
        composeRule.onNodeWithText("Herbs · 24 × 12 in").assertIsDisplayed()
    }
}
