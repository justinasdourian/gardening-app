package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class YardMapTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clicked = mutableListOf<Square>()
    private val edited = mutableListOf<Long>()
    private val drags = mutableListOf<Pair<Long, BedPlacement>>()
    private var drops = 0
    private var finished = 0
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
    )

    private fun showMap(beds: List<Bed>, mode: YardMode = YardMode.Garden) {
        composeRule.setContent {
            GardenTheme {
                YardMap(
                    beds = beds,
                    plantings = YardPreviewData.state.plantings,
                    today = YardPreviewData.today,
                    selectedSquare = null,
                    mode = mode,
                    viewport = viewport,
                    onSquareClick = { clicked += it },
                    editCallbacks = callbacks,
                )
            }
        }
        composeRule.waitForIdle()
    }

    /** Where a square is drawn on screen, through the same geometry the map uses. */
    private fun centerOf(bed: Bed, row: Int, column: Int): Offset {
        val cell = YardGeometry.squareToYardCell(bed.rowCount, bed.columnCount, bed.placement, row, column)
        return viewport.offset + Offset(cell.x + 0.5f, cell.y + 0.5f) * viewport.zoom
    }

    private fun tap(point: Offset) {
        composeRule.onRoot().performTouchInput { click(point) }
        composeRule.waitForIdle()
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
    fun `tapping a square in an upright bed reports that square`() {
        showMap(listOf(YardPreviewData.beds.first()))
        val bed = YardPreviewData.beds.first()

        tap(centerOf(bed, row = 5, column = 3))

        assertEquals(listOf(Square(bed.id, 5, 3)), clicked)
    }

    @Test
    fun `tapping a square in a turned bed reports the square drawn there`() {
        val turned = YardPreviewData.beds[1]
        showMap(listOf(turned))

        tap(centerOf(turned, row = 4, column = 1))

        assertEquals(listOf(Square(turned.id, 4, 1)), clicked)
    }

    @Test
    fun `tapping a tall bed that already fills the map opens a square instead of zooming again`() {
        val tall = Bed(9, "Tall", rowCount = 20, columnCount = 2, placement = BedPlacement(0, 0))
        showMap(listOf(tall))

        tap(centerOf(tall, row = 10, column = 1))
        val zoomedIn = viewport.zoom
        tap(centerOf(tall, row = 10, column = 1))

        assertTrue(zoomedIn < 28f * composeRule.density.density)
        assertEquals(listOf(Square(tall.id, 10, 1)), clicked)
    }

    @Test
    fun `tapping empty yard does nothing`() {
        showMap(listOf(YardPreviewData.beds.first()))

        tap(Offset(2f, 2f))

        assertTrue(clicked.isEmpty())
    }

    @Test
    fun `tapping a name tag opens its bed for editing`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed))
        val top = viewport.offset + Offset(1f, bed.footprint.top.toFloat()) * viewport.zoom

        tap(top + Offset(10f, -6f))

        assertEquals(listOf(bed.id), edited)
        assertTrue(clicked.isEmpty())
    }

    @Test
    fun `holding a bed opens it for editing`() {
        val bed = YardPreviewData.beds.first()
        showMap(listOf(bed))

        composeRule.onRoot().performTouchInput { longClick(center(bed)) }

        assertEquals(listOf(bed.id), edited)
        assertEquals(1, drops)
    }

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
}
