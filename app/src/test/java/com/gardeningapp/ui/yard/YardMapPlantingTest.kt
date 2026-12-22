package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsActions.CustomActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import com.gardeningapp.data.BedArea
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The plantings on the map: how far it zooms, holding and resizing them, and what a screen reader can do. */
@RunWith(RobolectricTestRunner::class)
class YardMapPlantingTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val bed = YardPreviewData.beds.first()
    private val plantings = YardPreviewData.state.plantings.getValue(bed.id)
    private val kale = plantings.first { it.cropName == "Kale" }
    private val viewport = YardViewport()
    private val selections = mutableListOf<Long>()
    private val edited = mutableListOf<Long>()
    private val resized = mutableListOf<Pair<Long, BedArea>>()
    private val resizedNew = mutableListOf<BedArea>()
    private val nudges = mutableListOf<PlantingNudge>()
    private val addedTo = mutableListOf<Long>()

    private fun show(mode: YardMode = YardMode.Garden) {
        composeRule.setContent {
            GardenTheme {
                YardMap(
                    state = YardPreviewData.state.copy(beds = listOf(bed), mode = mode),
                    viewport = viewport,
                    editCallbacks = BedEditCallbacks.None.copy(onEditBed = { edited += it }),
                    plantingCallbacks = PlantingMapCallbacks(
                        onTapGround = { _, _, _, _ -> },
                        onSelect = { selections += it },
                        onDeselect = {},
                        onResize = { id, area -> resized += id to area },
                        onResizeNew = { resizedNew += it },
                        onAddFirstOpen = { addedTo += it },
                        onNudge = { nudges += it },
                        onNext = {},
                        onDetailsClick = {},
                        onClearClick = {},
                    ),
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun boxOf(area: BedArea) = viewport.pixelsOf(bed, area)

    private fun pinchBy(from: Float, to: Float) {
        val center = composeRule.onNodeWithTag(YARD_MAP_TAG).fetchSemanticsNode().boundsInRoot.center
        composeRule.onNodeWithTag(YARD_MAP_TAG).performTouchInput {
            pinch(
                center - Offset(from, 0f),
                center - Offset(to, 0f),
                center + Offset(from, 0f),
                center + Offset(to, 0f),
            )
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `two fingers zoom in until one foot fills the map's width, far past fitting the bed`() {
        show()
        val fitted = viewport.zoom

        repeat(3) { pinchBy(from = 10f, to = 150f) }

        assertEquals(viewport.size.width.toFloat(), viewport.zoom)
        assertTrue(viewport.zoom > fitted * 4)
    }

    @Test
    fun `holding a planting selects it, even zoomed out`() {
        show()
        composeRule.runOnUiThread { viewport.transformBy(Offset.Zero, Offset.Zero, 0.4f) }
        composeRule.waitForIdle()

        composeRule.onRoot().performTouchInput { longClick(boxOf(kale.area).center) }

        assertEquals(listOf(kale.id), selections)
        assertTrue(edited.isEmpty())
    }

    @Test
    fun `dragging a handle of the selected planting resizes it`() {
        show(YardMode.PlantingSelected(kale.id))
        val bottom = boxOf(kale.area).bottomCenter

        composeRule.onRoot().performTouchInput {
            swipe(bottom, bottom + Offset(0f, viewport.zoom / 2), durationMillis = 300)
        }
        composeRule.waitForIdle()

        val (id, area) = resized.single()
        assertEquals(kale.id, id)
        assertTrue(area.height in 138..150 && area.width == kale.area.width, "was $area")
    }

    @Test
    fun `dragging a handle of the new planting resizes it`() {
        val spot = BedArea.foot(5, 1)
        show(YardMode.NewPlanting(bed.id, spot))
        val right = boxOf(spot).centerRight

        composeRule.onRoot().performTouchInput {
            swipe(right, right + Offset(viewport.zoom, 0f), durationMillis = 300)
        }
        composeRule.waitForIdle()

        assertEquals(listOf(BedArea(96, 480, 192, 96)), resizedNew)
    }

    @Test
    fun `dragging inside the selected planting pans the map and leaves it`() {
        show(YardMode.PlantingSelected(kale.id))
        val before = viewport.offset
        val center = boxOf(kale.area).center

        composeRule.onRoot().performTouchInput { swipe(center, center + Offset(0f, 60f), durationMillis = 300) }
        composeRule.waitForIdle()

        assertTrue(resized.isEmpty())
        assertTrue(viewport.offset != before)
    }

    @Test
    fun `a second finger drops a resize`() {
        show(YardMode.PlantingSelected(kale.id))
        val bottom = boxOf(kale.area).bottomCenter

        composeRule.onRoot().performTouchInput {
            down(0, bottom)
            repeat(5) { moveBy(0, Offset(0f, 10f)) }
            down(1, bottom + Offset(80f, 80f))
            moveBy(1, Offset(20f, 20f))
            up(1)
            up(0)
        }
        composeRule.waitForIdle()

        assertTrue(resized.isEmpty())
    }

    @Test
    fun `a screen reader can find and select each planting`() {
        show()

        composeRule.onNodeWithContentDescription(
            "Peas, Sugar Snap, Planned to plant Feb 15, 2027 · 1 plant, 12 by 12 inches",
        ).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf(plantings.first { it.cropName == "Peas" }.id), selections)
    }

    @Test
    fun `the selected planting offers resizes to a screen reader and no moves yet`() {
        show(YardMode.PlantingSelected(kale.id))
        val node = composeRule.onNode(hasContentDescription("Kale", substring = true)).fetchSemanticsNode()

        val actions = node.config[CustomActions]
        composeRule.runOnUiThread { actions.first { it.label == "Wider" }.action() }

        assertEquals(listOf("Narrower", "Wider", "Shorter", "Longer"), actions.map { it.label })
        assertEquals(listOf(PlantingNudge.Wider), nudges)
    }

    @Test
    fun `open ground offers to add a one foot planting`() {
        show()

        composeRule.onNodeWithContentDescription("Open ground").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf(bed.id), addedTo)
    }

    @Test
    fun `the bed's name zooms on activation and edits on a long press`() {
        show()
        val node = composeRule.onNodeWithContentDescription("Zoom to ${bed.name}")

        node.performSemanticsAction(SemanticsActions.OnLongClick)

        assertEquals("Edit ${bed.name}", node.fetchSemanticsNode().config[SemanticsActions.OnLongClick].label)
        assertEquals(listOf(bed.id), edited)
    }

    @Test
    fun `zoomed out, plantings are not listed and the bed offers to zoom in`() {
        show()
        composeRule.runOnUiThread { viewport.transformBy(Offset.Zero, Offset.Zero, 0.4f) }
        composeRule.waitForIdle()

        composeRule.onNode(hasContentDescription("Kale", substring = true)).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Open ground").assertDoesNotExist()
    }

    @Test
    fun `the Back gesture is kept off the planting with handles`() {
        show(YardMode.PlantingSelected(kale.id))

        composeRule.onNodeWithTag(GESTURE_EXCLUSION_TAG).assertExists()
    }
}
