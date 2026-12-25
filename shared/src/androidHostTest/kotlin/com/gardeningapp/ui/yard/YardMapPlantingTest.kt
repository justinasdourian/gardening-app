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
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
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
    private val moved = mutableListOf<Triple<Long, Long, BedArea>>()
    private val movedNew = mutableListOf<Pair<Long, BedArea>>()
    private var blockedDrops = 0

    /** An empty 3 by 3 bed just past the first, close enough for both to be shown close up. */
    private val secondBed = YardPreviewData.beds[2].copy(placement = BedPlacement(4, 0))

    private fun show(mode: YardMode = YardMode.Garden, beds: List<Bed> = listOf(bed)) {
        composeRule.setContent {
            GardenTheme {
                YardMap(
                    state = YardPreviewData.state.copy(beds = beds, mode = mode),
                    viewport = viewport,
                    editCallbacks = BedEditCallbacks.None.copy(onEditBed = { edited += it }),
                    plantingCallbacks = PlantingMapCallbacks(
                        onTapGround = { _, _, _, _ -> },
                        onSelect = { selections += it },
                        onDeselect = {},
                        onResize = { id, area -> resized += id to area },
                        onResizeNew = { resizedNew += it },
                        onMove = { id, bedId, area -> moved += Triple(id, bedId, area) },
                        onMoveNew = { bedId, area -> movedNew += bedId to area },
                        onDropBlocked = { blockedDrops++ },
                        onMoveToBed = {},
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

    /** Drags from [from] by [feet] across and down, in steps, as a finger does. */
    private fun drag(from: Offset, feet: Offset) {
        composeRule.onRoot().performTouchInput {
            swipe(from, from + feet * viewport.zoom, durationMillis = 300)
        }
        composeRule.waitForIdle()
    }

    private fun holdThenDrag(from: Offset, feet: Offset) {
        composeRule.onRoot().performTouchInput {
            down(from)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(10) { moveBy(feet * (viewport.zoom / 10)) }
            up()
        }
        composeRule.waitForIdle()
    }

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
    fun `dragging inside the selected planting moves it and leaves the map where it was`() {
        show(YardMode.PlantingSelected(kale.id))
        val before = viewport.offset

        drag(boxOf(kale.area).center, Offset(0f, 2f))

        assertEquals(listOf(Triple(kale.id, bed.id, BedArea.foot(4, 0))), moved)
        assertEquals(before, viewport.offset)
    }

    @Test
    fun `dragging outside the selected planting pans the map and leaves it`() {
        show(YardMode.PlantingSelected(kale.id))
        val before = viewport.offset

        drag(boxOf(BedArea.foot(5, 2)).center, Offset(0f, 0.5f))

        assertTrue(moved.isEmpty())
        assertTrue(viewport.offset != before)
    }

    @Test
    fun `holding any planting selects it and a drag moves it in one motion`() {
        show()

        holdThenDrag(boxOf(kale.area).center, Offset(0f, 2f))

        assertEquals(listOf(kale.id), selections)
        assertEquals(listOf(Triple(kale.id, bed.id, BedArea.foot(4, 0))), moved)
    }

    @Test
    fun `holding a planting without moving it leaves it where it is`() {
        show()

        holdThenDrag(boxOf(kale.area).center, Offset.Zero)

        assertTrue(moved.isEmpty())
    }

    @Test
    fun `a planting dropped on another one goes back and says why`() {
        show(YardMode.PlantingSelected(kale.id))

        drag(boxOf(kale.area).center, Offset(2f, 0f))

        assertTrue(moved.isEmpty())
        assertEquals(1, blockedDrops)
    }

    @Test
    fun `a planting dropped on bare yard goes back without a word`() {
        show(YardMode.PlantingSelected(kale.id))

        drag(boxOf(kale.area).center, Offset(-1.5f, 0f))

        assertTrue(moved.isEmpty())
        assertEquals(0, blockedDrops)
    }

    @Test
    fun `a planting passes over others to where it fits`() {
        val garlic = plantings.first { it.cropName == "Garlic" }
        show(YardMode.PlantingSelected(garlic.id))

        drag(boxOf(garlic.area).center, Offset(0f, 4f))

        assertEquals(listOf(Triple(garlic.id, bed.id, BedArea.foot(4, 0))), moved)
    }

    @Test
    fun `a planting drops into another bed`() {
        show(YardMode.PlantingSelected(kale.id), beds = listOf(bed, secondBed))

        drag(boxOf(kale.area).center, Offset(4f, 0f))

        assertEquals(listOf(Triple(kale.id, secondBed.id, BedArea.foot(2, 0))), moved)
    }

    @Test
    fun `a new planting can be moved before Next`() {
        show(YardMode.NewPlanting(bed.id, BedArea.foot(4, 1)))

        drag(boxOf(BedArea.foot(4, 1)).center, Offset(1f, 0f))

        assertEquals(listOf(bed.id to BedArea.foot(4, 2)), movedNew)
    }

    @Test
    fun `a second finger puts a lifted planting back`() {
        show(YardMode.PlantingSelected(kale.id))
        val center = boxOf(kale.area).center

        composeRule.onRoot().performTouchInput {
            down(0, center)
            repeat(5) { moveBy(0, Offset(0f, viewport.zoom / 3)) }
            down(1, center + Offset(80f, 80f))
            moveBy(1, Offset(20f, 20f))
            up(1)
            up(0)
        }
        composeRule.waitForIdle()

        assertTrue(moved.isEmpty())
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
    fun `the selected planting offers moves and resizes to a screen reader`() {
        show(YardMode.PlantingSelected(kale.id))
        val node = composeRule.onNode(hasContentDescription("Kale", substring = true)).fetchSemanticsNode()

        val actions = node.config[CustomActions]
        composeRule.runOnUiThread { actions.first { it.label == "Wider" }.action() }

        val expected = listOf("Move up", "Move down", "Move left", "Move right") +
            listOf("Narrower", "Wider", "Shorter", "Longer")
        assertEquals(expected, actions.map { it.label })
        assertEquals(listOf(PlantingNudge.Wider), nudges)
    }

    @Test
    fun `a screen reader can move the selected planting to another bed with room`() {
        show(YardMode.PlantingSelected(kale.id), beds = listOf(bed, secondBed))
        val node = composeRule.onNode(hasContentDescription("Kale", substring = true)).fetchSemanticsNode()

        val actions = node.config[CustomActions]

        assertEquals("Move to Bed 3", actions.last().label)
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
