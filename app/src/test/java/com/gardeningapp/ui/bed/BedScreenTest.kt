package com.gardeningapp.ui.bed

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPoint
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.yard.YardPreviewData
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BedScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val bed = YardPreviewData.beds.first()
    private val plantings = YardPreviewData.state.plantings.getValue(bed.id)
    private val garlic = plantings.first { it.cropName == "Garlic" }
    private val peas = plantings.first { it.cropName == "Peas" }
    private val viewport = BedViewport()
    private val taps = mutableListOf<BedPoint>()
    private val selections = mutableListOf<Long>()
    private var backs = 0
    private var closes = 0
    private var adds = 0

    private fun state(selectedId: Long? = null, overlay: PlantingOverlay = PlantingOverlay.None) = BedUiState(
        isLoaded = true,
        bed = bed,
        plantings = plantings,
        today = YardPreviewData.today,
        selectedId = selectedId,
        overlay = overlay,
    )

    private fun show(state: BedUiState) {
        composeRule.setContent {
            GardenTheme {
                BedScreen(
                    state = state,
                    viewport = viewport,
                    callbacks = BedCallbacks(
                        onBack = { backs++ },
                        onTap = { point, _, _ -> taps += point },
                        onSelect = { selections += it },
                        onDeselect = { closes++ },
                        onDetailsClick = {},
                        onClearClick = {},
                        onAddFirstOpen = { adds++ },
                        onMessageDismiss = {},
                    ),
                    plantingCallbacks = PlantingCallbacks.None,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun tapAt(point: Offset) {
        composeRule.onNodeWithTag(BED_CANVAS_TAG).performTouchInput { click(point) }
        composeRule.waitForIdle()
    }

    @Test
    fun `the header names the bed and its size`() {
        show(state())

        composeRule.onNodeWithText("Garlic bed").assertIsDisplayed()
        composeRule.onNodeWithText("4 × 8 ft").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back to garden").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun `the bed opens fitted, with all of it on screen`() {
        show(state())

        val whole = viewport.pixelsOf(BedArea.bed(rowCount = 8, columnCount = 4))
        assertTrue(whole.left >= 0f && whole.top >= 0f)
        assertTrue(whole.right <= viewport.size.width && whole.bottom <= viewport.size.height)
        assertEquals(viewport.fitZoom, viewport.zoom)
    }

    @Test
    fun `tapping reports the point in the bed`() {
        show(state())
        val middleOfRow3 = viewport.pixelsOf(BedArea.foot(3, 1)).center

        tapAt(middleOfRow3)

        assertEquals(listOf(BedPoint(96 + 48, 3 * 96 + 48)), taps)
    }

    @Test
    fun `two fingers zoom in, but never out past the fit`() {
        show(state())
        val center = composeRule.onNodeWithTag(BED_CANVAS_TAG).fetchSemanticsNode().boundsInRoot.center

        composeRule.onNodeWithTag(BED_CANVAS_TAG).performTouchInput {
            pinch(
                center - Offset(20f, 0f),
                center - Offset(60f, 0f),
                center + Offset(20f, 0f),
                center + Offset(60f, 0f),
            )
        }
        composeRule.waitForIdle()
        assertTrue(viewport.zoom > viewport.fitZoom)

        composeRule.onNodeWithTag(BED_CANVAS_TAG).performTouchInput {
            pinch(
                center - Offset(100f, 0f),
                center - Offset(5f, 0f),
                center + Offset(100f, 0f),
                center + Offset(5f, 0f),
            )
        }
        composeRule.waitForIdle()
        assertEquals(viewport.fitZoom, viewport.zoom)
        assertTrue(taps.isEmpty())
    }

    @Test
    fun `each planting can be found and selected by a screen reader`() {
        show(state())

        composeRule.onNodeWithContentDescription(
            "Peas, Sugar Snap, Planned to plant Feb 15, 2027 · 1 plant, 12 by 12 inches",
        )
            .performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf(peas.id), selections)
    }

    @Test
    fun `open ground offers to add a one foot planting`() {
        show(state())

        composeRule.onNode(hasContentDescription("Open ground")).assertIsDisplayed()
    }

    @Test
    fun `the tray says what is selected, when it went in and how big it is`() {
        show(state(selectedId = garlic.id))

        composeRule.onNodeWithText("Garlic · Music").assertIsDisplayed()
        composeRule.onNodeWithText("Planted Oct 20 · 1 plant").assertIsDisplayed()
        composeRule.onNodeWithText("12 × 12 in").assertIsDisplayed()
        composeRule.onNodeWithText("Details").assertIsDisplayed()
        composeRule.onNodeWithText("Clear").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        assertEquals(1, closes)
    }

    @Test
    fun `a planned planting offers to cancel the plan`() {
        show(state(selectedId = peas.id))

        composeRule.onNodeWithText("Planned to plant Feb 15, 2027 · 1 plant").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel plan").assertIsDisplayed()
    }

    @Test
    fun `there is no tray until a planting is selected`() {
        show(state())

        composeRule.onNodeWithText("Details").assertDoesNotExist()
    }

    @Test
    fun `the planting form asks what is going in`() {
        val form =
            PlantingForm(
                bed.id,
                bed.name,
                BedArea.foot(1, 1),
                editingPlantingId = null,
                plantedDate = YardPreviewData.today,
            )

        show(state(overlay = PlantingOverlay.Form(form)))

        composeRule.onNodeWithText("What’s going in here?").assertIsDisplayed()
    }

    @Test
    fun `the details sheet says how long ago a planting went in`() {
        show(state(selectedId = garlic.id, overlay = PlantingOverlay.Details(garlic.id)))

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

        show(state(selectedId = garlic.id, overlay = clear))

        composeRule.onNodeWithText("When did the garlic come out?", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Small bulbs").assertIsDisplayed()
        composeRule.onNodeWithText("Today · 46 days in the ground").assertIsDisplayed()
    }

    @Test
    fun `clearing a planned crop cancels the plan without asking for a date`() {
        val clear = PlantingOverlay.Clear(
            peas.id,
            peas.plantedDate,
            peas.plantedDate,
            isCancelingPlan = true,
        )

        show(state(selectedId = peas.id, overlay = clear))

        composeRule.onNodeWithText("Cancel this plan?").assertIsDisplayed()
        composeRule.onNodeWithText("Came out").assertDoesNotExist()
    }
}
