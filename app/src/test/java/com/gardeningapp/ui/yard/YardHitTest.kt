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
    fun `the squares of a tall bed meet on whole feet`() {
        val tall = Bed(4, "Tall", rowCount = 8, columnCount = 2, placement = BedPlacement(0, 0))
        val zoomedIn = YardView(zoom = 100f, offset = Offset.Zero)
        fun at(x: Float, y: Float) = findTouch(listOf(tall), zoomedIn, Offset(x, y), sizes)

        assertEquals(YardTouch.Square(tall, BedSquare(row = 0, column = 0)), at(99f, 99f))
        assertEquals(YardTouch.Square(tall, BedSquare(row = 1, column = 1)), at(101f, 101f))
        assertEquals(YardTouch.Square(tall, BedSquare(row = 6, column = 0)), at(99f, 699f))
        assertEquals(YardTouch.Square(tall, BedSquare(row = 7, column = 0)), at(99f, 701f))
    }

    @Test
    fun `a tap on a bed's frame counts for the nearest square`() {
        assertEquals(YardTouch.Square(upright, BedSquare(row = 0, column = 0)), touch(-1.5f, 0.5f))
        assertEquals(YardTouch.Square(upright, BedSquare(row = 7, column = 3)), touch(41.5f, 81.5f))
        assertNull(touch(43f, 40f))
    }

    @Test
    fun `where beds touch, a square wins over the neighbor's frame`() {
        val neighbor = Bed(5, "Neighbor", rowCount = 8, columnCount = 4, placement = BedPlacement(4, 0))

        val hit = findTouch(listOf(upright, neighbor), view, Offset(39f, 5f), sizes)

        assertEquals(YardTouch.Square(upright, BedSquare(row = 0, column = 3)), hit)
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
        assertNull(findTouch(listOf(negative), view, Offset(3f, 3f), sizes))
    }

    @Test
    fun `a point is over a bed anywhere in its footprint or frame`() {
        assertTrue(isOverBed(upright, view, Offset(39f, 79f), minFramePadding = 2f))
        assertTrue(isOverBed(upright, view, Offset(41f, 10f), minFramePadding = 2f))
        assertFalse(isOverBed(upright, view, Offset(43f, 10f), minFramePadding = 2f))
    }
}
