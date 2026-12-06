package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedSquare
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class YardHitTest {
    private val upright = Bed(1, "Upright", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
    private val turned =
        Bed(2, "Turned", rowCount = 6, columnCount = 2, placement = BedPlacement(6, 0, quarterTurns = 1))

    @Test
    fun `a point in an upright bed hits the square drawn there`() {
        val hit = findHit(listOf(upright, turned), Offset(2.5f, 3.2f))

        assertEquals(YardHit(upright, BedSquare(row = 3, column = 2)), hit)
    }

    @Test
    fun `a point in a turned bed hits the square drawn there`() {
        // A quarter turn clockwise puts the top left square (0, 0) at the top right of the footprint.
        val hit = findHit(listOf(upright, turned), Offset(11.5f, 0.5f))

        assertEquals(YardHit(turned, BedSquare(row = 0, column = 0)), hit)
    }

    @Test
    fun `empty yard and the gap between beds hit nothing`() {
        assertNull(findHit(listOf(upright, turned), Offset(4.5f, 1f)))
        assertNull(findHit(emptyList(), Offset(0f, 0f)))
    }

    @Test
    fun `points left of or above the origin round toward the cell they are in`() {
        val negative = Bed(3, "Negative", rowCount = 2, columnCount = 2, placement = BedPlacement(-2, -2))

        assertEquals(BedSquare(0, 0), findHit(listOf(negative), Offset(-1.5f, -1.5f))?.square)
        assertNull(findHit(listOf(negative), Offset(0.1f, 0.1f)))
    }
}
