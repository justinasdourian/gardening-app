package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedSquare
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class YardHitTest {
    private val upright = Bed(1, "Upright", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
    private val turned =
        Bed(2, "Turned", rowCount = 6, columnCount = 2, placement = BedPlacement(6, 2, quarterTurns = 1))
    private val beds = listOf(upright, turned)

    /** 10 pixels per foot, with the yard origin at the map's origin. */
    private val view = YardView(zoom = 10f, offset = Offset.Zero)

    private val sizes = TouchSizes(tagReach = 20f, tagMinWidth = 60f, minFramePadding = 2f)

    private fun touch(x: Float, y: Float) = findTouch(beds, view, Offset(x, y), sizes)

    @Test
    fun `a point in an upright bed hits the square drawn there`() {
        assertEquals(YardTouch.Square(upright, BedSquare(row = 3, column = 2)), touch(25f, 32f))
    }

    @Test
    fun `a tap just past a drawn square edge stays on that square`() {
        // The 2 pixel frame shifts the drawn columns right: column 0 ends at 11 pixels, not 10.
        assertEquals(YardTouch.Square(upright, BedSquare(row = 0, column = 0)), touch(10.5f, 5f))
        // And the drawn rows start early at the bottom: row 7 starts at 68.5 pixels, not 70.
        assertEquals(YardTouch.Square(upright, BedSquare(row = 7, column = 0)), touch(5f, 69f))
    }

    @Test
    fun `a tap near either side of a square on a wide bed stays on that square`() {
        val wide = Bed(4, "Wide", rowCount = 4, columnCount = 8, placement = BedPlacement(0, 0))
        // At 100 pixels per foot the frame is 11 pixels, so column 3 is drawn from 302.75 to 400.
        val zoomedIn = YardView(zoom = 100f, offset = Offset.Zero)
        val expected = YardTouch.Square(wide, BedSquare(row = 1, column = 3))

        val nearLeftEdge = findTouch(listOf(wide), zoomedIn, Offset(305f, 150f), sizes)
        val nearRightEdge = findTouch(listOf(wide), zoomedIn, Offset(398f, 150f), sizes)

        assertEquals(expected, nearLeftEdge)
        assertEquals(expected, nearRightEdge)
    }

    @Test
    fun `a tap on a bed's frame counts for the nearest square`() {
        assertEquals(YardTouch.Square(upright, BedSquare(row = 0, column = 0)), touch(0.5f, 0.5f))
        assertEquals(YardTouch.Square(upright, BedSquare(row = 7, column = 3)), touch(39.5f, 79.5f))
    }

    @Test
    fun `a point in a turned bed hits the square drawn there`() {
        // A quarter turn clockwise puts the top left square (0, 0) at the top right of the footprint.
        assertEquals(YardTouch.Square(turned, BedSquare(row = 0, column = 0)), touch(115f, 25f))
    }

    @Test
    fun `empty yard and the gap between beds hit nothing`() {
        assertNull(touch(50f, 10f))
        assertNull(findTouch(emptyList(), view, Offset.Zero, sizes))
    }

    @Test
    fun `the strip above a bed is its name tag`() {
        assertEquals(YardTouch.Tag(turned), touch(70f, 15f))
    }

    @Test
    fun `a narrow bed's tag is at least as wide as the minimum`() {
        // The upright bed is 40 pixels wide, so its tag reaches 60.
        assertEquals(YardTouch.Tag(upright), touch(55f, -5f))
        assertNull(touch(65f, -5f))
    }

    @Test
    fun `points left of or above the origin round toward the cell they are in`() {
        val negative = Bed(3, "Negative", rowCount = 2, columnCount = 2, placement = BedPlacement(-2, -2))

        val hit = findTouch(listOf(negative), view, Offset(-15f, -15f), sizes)

        assertEquals(YardTouch.Square(negative, BedSquare(0, 0)), hit)
        assertNull(findTouch(listOf(negative), view, Offset(1f, 1f), sizes))
    }

    @Test
    fun `a point is over a bed anywhere in its footprint`() {
        assertTrue(isOverBed(upright, view, Offset(39f, 79f)))
        assertFalse(isOverBed(upright, view, Offset(41f, 10f)))
    }
}
