package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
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

    private val sizes = TouchSizes(tagReach = 20f, minFramePadding = 2f)

    /** Each tag as wide as its bed, or 60 pixels if the bed is narrower. */
    private fun tagWidths(bedsToTag: List<Bed>) = bedsToTag.associate { it.id to maxOf(it.footprint.width * 10f, 60f) }

    private fun touch(x: Float, y: Float) = findTouch(beds, view, Offset(x, y), sizes, tagWidths(beds))

    @Test
    fun `a point in an upright bed hits the square drawn there`() {
        assertEquals(YardTouch.Square(upright, BedArea.foot(row = 3, column = 2)), touch(25f, 32f))
    }

    @Test
    fun `the squares of a tall bed meet on whole feet`() {
        val tall = Bed(4, "Tall", rowCount = 8, columnCount = 2, placement = BedPlacement(0, 0))
        val zoomedIn = YardView(zoom = 100f, offset = Offset.Zero)
        fun at(x: Float, y: Float) = findTouch(listOf(tall), zoomedIn, Offset(x, y), sizes, tagWidths(listOf(tall)))

        assertEquals(YardTouch.Square(tall, BedArea.foot(row = 0, column = 0)), at(99f, 99f))
        assertEquals(YardTouch.Square(tall, BedArea.foot(row = 1, column = 1)), at(101f, 101f))
        assertEquals(YardTouch.Square(tall, BedArea.foot(row = 6, column = 0)), at(99f, 699f))
        assertEquals(YardTouch.Square(tall, BedArea.foot(row = 7, column = 0)), at(99f, 701f))
    }

    @Test
    fun `a tap on a bed's frame counts for the nearest square`() {
        assertEquals(YardTouch.Square(upright, BedArea.foot(row = 0, column = 0)), touch(-1.5f, 0.5f))
        assertEquals(YardTouch.Square(upright, BedArea.foot(row = 7, column = 3)), touch(41.5f, 81.5f))
        assertNull(touch(43f, 40f))
    }

    @Test
    fun `where beds touch, a square wins over the neighbor's frame`() {
        val neighbor = Bed(5, "Neighbor", rowCount = 8, columnCount = 4, placement = BedPlacement(4, 0))

        val hit =
            findTouch(listOf(upright, neighbor), view, Offset(39f, 5f), sizes, tagWidths(listOf(upright, neighbor)))

        assertEquals(YardTouch.Square(upright, BedArea.foot(row = 0, column = 3)), hit)
    }

    @Test
    fun `a point in a turned bed hits the square drawn there`() {
        // A quarter turn clockwise puts the top left square (0, 0) at the top right of the footprint.
        assertEquals(YardTouch.Square(turned, BedArea.foot(row = 0, column = 0)), touch(115f, 25f))
    }

    @Test
    fun `empty yard and the gap between beds hit nothing`() {
        assertNull(touch(50f, 10f))
        assertNull(findTouch(emptyList(), view, Offset.Zero, sizes, emptyMap()))
    }

    @Test
    fun `the strip above a bed is its name tag`() {
        assertEquals(YardTouch.Tag(turned), touch(70f, 15f))
    }

    @Test
    fun `a tag is tappable only along its width`() {
        // The upright bed is 40 pixels wide but its tag is 60.
        assertEquals(YardTouch.Tag(upright), touch(55f, -5f))
        assertNull(touch(65f, -5f))
    }

    @Test
    fun `a tag grown past its bed is tappable along its whole width`() {
        val widths = mapOf(1L to 100f, 2L to 60f)

        assertEquals(YardTouch.Tag(upright), findTouch(beds, view, Offset(95f, -5f), sizes, widths))
    }

    @Test
    fun `where two tags overlap, the edited bed's tag wins`() {
        val left = Bed(6, "Left", rowCount = 4, columnCount = 2, placement = BedPlacement(0, 20))
        val right = Bed(7, "Right", rowCount = 4, columnCount = 2, placement = BedPlacement(2, 20))
        val widths = mapOf(6L to 80f, 7L to 80f)

        val hit = findTouch(listOf(left, right), view, Offset(30f, 195f), sizes, widths, topBedId = 6)

        assertEquals(YardTouch.Tag(left), hit)
    }

    @Test
    fun `points left of or above the origin round toward the cell they are in`() {
        val negative = Bed(3, "Negative", rowCount = 2, columnCount = 2, placement = BedPlacement(-2, -2))

        val hit = findTouch(listOf(negative), view, Offset(-15f, -15f), sizes, tagWidths(listOf(negative)))

        assertEquals(YardTouch.Square(negative, BedArea.foot(0, 0)), hit)
        assertNull(findTouch(listOf(negative), view, Offset(3f, 3f), sizes, tagWidths(listOf(negative))))
    }

    @Test
    fun `a point is over a bed anywhere in its footprint or frame`() {
        assertTrue(isOverBed(upright, view, Offset(39f, 79f), minFramePadding = 2f))
        assertTrue(isOverBed(upright, view, Offset(41f, 10f), minFramePadding = 2f))
        assertFalse(isOverBed(upright, view, Offset(43f, 10f), minFramePadding = 2f))
    }
}
