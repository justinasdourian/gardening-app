package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.gardeningapp.data.Bed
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
    private val viewport = YardViewport()

    private fun showMap(beds: List<Bed>) {
        composeRule.setContent {
            GardenTheme {
                YardMap(
                    beds = beds,
                    plantings = YardPreviewData.state.plantings,
                    today = YardPreviewData.today,
                    selectedSquare = null,
                    viewport = viewport,
                    onSquareClick = { clicked += it },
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
    fun `the first beds are framed to fit the map`() {
        showMap(YardPreviewData.beds)

        assertTrue(viewport.hasFitted)
        assertEquals(viewport.minZoom, viewport.zoom, absoluteTolerance = 0.01f)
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
    fun `tapping empty yard does nothing`() {
        showMap(listOf(YardPreviewData.beds.first()))

        tap(Offset(2f, 2f))

        assertTrue(clicked.isEmpty())
    }
}
