package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.math.floor
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class YardMapTest {
    @get:Rule
    val composeRule = createComposeRule()

    /** The beds whose ground was tapped, while close enough to plant. */
    private val clicked = mutableListOf<Long>()
    private val edited = mutableListOf<Long>()
    private val drags = mutableListOf<Pair<Long, BedPlacement>>()
    private var drops = 0
    private var finished = 0
    private var canceled = 0
    private val startedAt = mutableListOf<YardCell>()
    private val startedInOpenGround = mutableListOf<YardCell>()
    private val moves = mutableListOf<BedPlacement>()
    private val viewport = YardViewport()
    private val callbacks = BedEditCallbacks(
        onEditBed = { edited += it },
        onFinishEditing = { finished++ },
        onBedDrag = { id, placement -> drags += id to placement },
        onBedDrop = { drops++ },
        onRotate = {},
        onRename = {},
        onRemove = {},
        onStopHighlighting = {},
        onStartAdding = { startedAt += it },
        onStartAddingInOpenGround = { startedInOpenGround += it },
        onMoveAdding = { moves += it },
        onResizeAdding = { _, _ -> },
        onCancelAdding = { canceled++ },
        onConfirmAdding = {},
    )

    private fun showMap(beds: List<Bed>, mode: YardMode = YardMode.Garden) {
        composeRule.setContent {
            GardenTheme {
                YardMap(
                    state = YardPreviewData.state.copy(beds = beds, mode = mode),
                    viewport = viewport,
                    editCallbacks = callbacks,
                    plantingCallbacks = PlantingMapCallbacks(
                        onTapGround = { bedId, _, _, _ -> clicked += bedId },
                        onSelect = {},
                        onDeselect = {},
                        onResize = { _, _ -> },
                        onResizeNew = {},
                        onMove = { _, _, _ -> },
                        onMoveNew = { _, _ -> },
                        onDropBlocked = {},
                        onMoveToBed = {},
                        onAddFirstOpen = {},
                        onNudge = {},
                        onNext = {},
                        onDetailsClick = {},
                        onClearClick = {},
                    ),
                )
            }
        }
        composeRule.waitForIdle()
    }

    /** Where a foot of a bed is drawn on screen, through the same geometry the map uses. */
    private fun centerOf(bed: Bed, row: Int, column: Int): Offset {
        val cell = YardGeometry.footToYardCell(bed, BedArea.foot(row, column))
        return viewport.offset + Offset(cell.x + 0.5f, cell.y + 0.5f) * viewport.zoom
    }

    private fun tap(point: Offset) {
        composeRule.onRoot().performTouchInput { click(point) }
        composeRule.waitForIdle()
    }

    @Test
    fun `the edited bed's name is drawn over the others`() {
        val beds = listOf(1L, 2L, 3L).map { Bed(it, "Bed $it", 4, 4, BedPlacement(it.toInt() * 5, 0)) }

        assertEquals(listOf(1L, 3L, 2L), namingOrder(beds, editedBedId = 2).map { it.id })
    }

    @Test
    @Config(qualifiers = "w700dp-h300dp")
    fun `sideways the beds are framed down to the foot of the map`() {
        showMap(listOf(Bed(id = 1, name = "Tall", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))))
        composeRule.waitForIdle()

        val below = viewport.size.height - (viewport.offset.y + 8 * viewport.zoom)
        val foot = with(composeRule.density) { 60.dp.toPx() }
        assertTrue(below < foot, "$below pixels are left under the bed")
    }

    @Test
    fun `an empty yard centers the origin so a new bed lands in range`() {
        showMap(emptyList())

        val cell = viewport.centerCell()

        assertEquals(0, cell.x)
        assertEquals(0, cell.y)
        assertTrue(viewport.zoom > 1f)
    }

    @Test
    fun `a map panned far away still offers a spot in range for a new bed`() {
        showMap(emptyList())

        viewport.transformBy(Offset.Zero, Offset(-1_000_000f, 1_000_000f), 1f)
        val cell = viewport.centerCell()

        assertTrue(cell.x in -YardGeometry.MAX_COORDINATE..YardGeometry.MAX_COORDINATE)
        assertTrue(cell.y in -YardGeometry.MAX_COORDINATE..YardGeometry.MAX_COORDINATE)
    }

    @Test
    fun `the first beds are framed to fit the map`() {
        showMap(YardPreviewData.beds)

        assertTrue(viewport.hasFitted)
        val bounds = requireNotNull(YardPreviewData.beds.bounds())
        val topLeft = viewport.toYard(Offset.Zero)
        val bottomRight = viewport.toYard(Offset(viewport.size.width.toFloat(), viewport.size.height.toFloat()))
        assertTrue(topLeft.x <= bounds.left && topLeft.y <= bounds.top)
        assertTrue(bottomRight.x >= bounds.right && bottomRight.y >= bounds.bottom)
    }

    @Test
    fun `tapping a bed's ground reports it`() {
        showMap(listOf(YardPreviewData.beds.first()))
        val bed = YardPreviewData.beds.first()

        tap(centerOf(bed, row = 5, column = 3))

        assertEquals(listOf(bed.id), clicked)
    }

    @Test
    fun `tapping a turned bed reports it`() {
        val turned = YardPreviewData.beds[1]
        showMap(listOf(turned))

        tap(centerOf(turned, row = 4, column = 1))

        assertEquals(listOf(turned.id), clicked)
    }

    @Test
    fun `tapping empty yard does nothing`() {
        showMap(listOf(YardPreviewData.beds.first()))

        tap(Offset(2f, 2f))

        assertTrue(clicked.isEmpty())
    }

    @Test
    fun `tapping a name tag zooms to its bed without editing it`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed))
        composeRule.runOnUiThread { viewport.transformBy(Offset.Zero, Offset.Zero, 0.5f) }
        composeRule.waitForIdle()
        val before = viewport.zoom

        tap(nameOf(bed))

        assertTrue(viewport.zoom > before)
        assertTrue(edited.isEmpty() && clicked.isEmpty())
    }

    @Test
    fun `holding a bed's name opens it for editing`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed))

        composeRule.onRoot().performTouchInput { longClick(nameOf(bed)) }

        assertEquals(listOf(bed.id), edited)
        assertEquals(1, drops)
    }

    @Test
    fun `holding a bed's ground no longer edits it`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed))

        composeRule.onRoot().performTouchInput { longClick(centerOf(bed, row = 5, column = 2)) }

        assertTrue(edited.isEmpty() && clicked.isEmpty() && startedAt.isEmpty())
        assertEquals(0, drops)
    }

    /** A spot on the bed's name, just above its top-left corner. */
    private fun nameOf(bed: Bed): Offset =
        viewport.offset + Offset(bed.footprint.left.toFloat(), bed.footprint.top.toFloat()) * viewport.zoom +
            Offset(10f, -6f)

    @Test
    fun `while editing, dragging inside the selected bed moves it by whole feet`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed), YardMode.Editing(bed.id))
        val start = centerOf(bed, row = 2, column = 1)
        val feet = 2
        val end = start + Offset(feet * viewport.zoom + viewport.zoom * 0.2f, 0f)

        composeRule.onRoot().performTouchInput { swipe(start, end, durationMillis = 200) }
        composeRule.waitForIdle()

        assertEquals(bed.id to BedPlacement(feet, 0), drags.last())
        assertEquals(1, drops)
    }

    @Test
    fun `while editing, dragging outside the selected bed pans the map`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed), YardMode.Editing(bed.id))
        val before = viewport.offset

        composeRule.onRoot().performTouchInput { swipe(Offset(300f, 300f), Offset(250f, 280f), durationMillis = 200) }
        composeRule.waitForIdle()

        assertTrue(drags.isEmpty())
        assertTrue(viewport.offset != before)
    }

    @Test
    fun `while editing, tapping empty yard finishes and tapping another bed switches`() {
        val first = YardPreviewData.beds.first()
        val second = YardPreviewData.beds[2]
        showMap(listOf(first, second), YardMode.Editing(first.id))

        tap(Offset(2f, 2f))
        tap(centerOf(second, row = 1, column = 1))

        assertEquals(1, finished)
        assertEquals(listOf(second.id), edited)
        assertTrue(clicked.isEmpty())
    }

    private fun center(bed: Bed) = centerOf(bed, row = 2, column = 2)

    @Test
    fun `tapping a bed acts at once, without waiting for a second tap`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed))
        composeRule.mainClock.autoAdvance = false

        composeRule.onRoot().performTouchInput { click(centerOf(bed, row = 2, column = 2)) }

        assertEquals(1, clicked.size)
    }

    @Test
    fun `tapping open ground waits out the double tap window before it counts`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed), YardMode.Editing(bed.id))
        composeRule.mainClock.autoAdvance = false

        composeRule.onRoot().performTouchInput { click(Offset(2f, 2f)) }
        assertEquals(0, finished)
        composeRule.mainClock.advanceTimeBy(1_000)

        assertEquals(1, finished)
    }

    @Test
    fun `double tapping open ground and dragging down zooms in about the first tap`() {
        showMap(listOf(YardPreviewData.beds.first()))
        val ground = Offset(2f, 2f)
        val before = viewport.zoom
        val yardPointBefore = viewport.toYard(ground)

        composeRule.onRoot().performTouchInput {
            click(ground)
            advanceEventTime(100)
            down(ground)
            repeat(10) { moveBy(Offset(0f, 20f)) }
            up()
        }
        composeRule.waitForIdle()

        assertTrue(viewport.zoom > before)
        val yardPointAfter = viewport.toYard(ground)
        assertEquals(yardPointBefore.x, yardPointAfter.x, absoluteTolerance = 0.01f)
        assertEquals(yardPointBefore.y, yardPointAfter.y, absoluteTolerance = 0.01f)
    }

    @Test
    fun `double tapping open ground and dragging up zooms out`() {
        showMap(listOf(YardPreviewData.beds.first()))
        val ground = Offset(2f, 2f)
        composeRule.runOnUiThread { viewport.transformBy(Offset.Zero, Offset.Zero, 2f) }
        val before = viewport.zoom

        composeRule.onRoot().performTouchInput {
            click(ground)
            advanceEventTime(100)
            down(ground)
            repeat(10) { moveBy(Offset(0f, -20f)) }
            up()
        }
        composeRule.waitForIdle()

        assertTrue(viewport.zoom < before)
    }

    @Test
    fun `a still double tap on open ground does nothing`() {
        showMap(listOf(YardPreviewData.beds.first()))
        val before = viewport.zoom

        composeRule.onRoot().performTouchInput {
            click(Offset(2f, 2f))
            advanceEventTime(100)
            click(Offset(2f, 2f))
        }
        composeRule.waitForIdle()

        assertEquals(before, viewport.zoom)
        assertEquals(0, finished)
    }

    @Test
    fun `a double tap that starts on a bed doesn't zoom`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed))
        val before = viewport.zoom
        val onBed = centerOf(bed, row = 2, column = 2)

        composeRule.onRoot().performTouchInput {
            click(onBed)
            advanceEventTime(100)
            down(onBed)
            repeat(10) { moveBy(Offset(0f, 20f)) }
            up()
        }
        composeRule.waitForIdle()

        assertEquals(before, viewport.zoom)
    }

    @Test
    fun `holding open ground starts a new bed outline centered on that cell`() {
        showMap(listOf(YardPreviewData.beds.first()))
        val ground = Offset(2f, 2f)
        val feet = viewport.toYard(ground)

        composeRule.onRoot().performTouchInput { longClick(ground) }

        assertEquals(listOf(YardCell(floor(feet.x).toInt(), floor(feet.y).toInt())), startedAt)
        assertTrue(edited.isEmpty())
        assertEquals(0, drops)
    }

    @Test
    fun `holding open ground while a bed is being edited pans instead`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed), YardMode.Editing(bed.id))

        composeRule.onRoot().performTouchInput { longClick(Offset(2f, 2f)) }

        assertTrue(startedAt.isEmpty())
    }

    private val outline = YardMode.Adding(
        YardPreviewData.beds.first().placement,
        rowCount = 4,
        columnCount = 4,
        name = "Bed 9",
    )

    private fun outlineCenter() = viewport.offset +
        Offset(outline.placement.yardX + 2f, outline.placement.yardY + 2f) * viewport.zoom

    @Test
    fun `dragging the outline moves it by whole feet`() {
        showMap(listOf(YardPreviewData.beds.first()), outline)
        val start = outlineCenter()
        val end = start + Offset(3 * viewport.zoom + viewport.zoom * 0.2f, -viewport.zoom * 2)

        composeRule.onRoot().performTouchInput { swipe(start, end, durationMillis = 200) }
        composeRule.waitForIdle()

        assertEquals(
            outline.placement.copy(yardX = outline.placement.yardX + 3, yardY = outline.placement.yardY - 2),
            moves.last(),
        )
        assertTrue(drags.isEmpty())
        assertEquals(0, drops)
    }

    @Test
    fun `dragging outside the outline pans the map`() {
        showMap(listOf(YardPreviewData.beds.first()), outline)
        val before = viewport.offset

        composeRule.onRoot().performTouchInput { swipe(Offset(300f, 300f), Offset(250f, 280f), durationMillis = 200) }
        composeRule.waitForIdle()

        assertTrue(moves.isEmpty())
        assertTrue(viewport.offset != before)
    }

    @Test
    fun `tapping outside the outline cancels it and tapping the outline doesn't`() {
        showMap(listOf(YardPreviewData.beds.first()), outline)
        composeRule.mainClock.autoAdvance = true

        tap(outlineCenter())
        assertEquals(0, canceled)
        tap(Offset(2f, 2f))
        composeRule.mainClock.advanceTimeBy(1_000)

        assertEquals(1, canceled)
    }

    @Test
    fun `the Add a bed accessibility action puts the outline in open ground`() {
        showMap(listOf(YardPreviewData.beds.first()))
        val node = composeRule.onNodeWithTag(YARD_MAP_TAG)

        val action = node.fetchSemanticsNode().config[SemanticsActions.CustomActions].single()
        composeRule.runOnUiThread { action.action() }

        assertEquals("Add a bed", action.label)
        assertEquals(1, startedInOpenGround.size)
    }
}
