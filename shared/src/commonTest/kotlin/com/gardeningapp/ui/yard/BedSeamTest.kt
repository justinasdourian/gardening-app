package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedPlacement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BedSeamTest {
    private val wide = bedAt(0, 5, rows = 3, columns = 6)

    private fun bedAt(x: Int, y: Int, rows: Int, columns: Int) = Bed(1, "Bed", rows, columns, BedPlacement(x, y))

    private fun seam(other: Bed) = seamBetween(wide.footprint, other.footprint)

    @Test
    fun `beds side by side meet along the length they share`() {
        assertEquals(BedSeam(Offset(6f, 5f), Offset(6f, 8f)), seam(bedAt(6, 0, rows = 8, columns = 2)))
    }

    @Test
    fun `beds stacked end to end meet along the length they share`() {
        assertEquals(BedSeam(Offset(4f, 8f), Offset(6f, 8f)), seam(bedAt(4, 8, rows = 2, columns = 4)))
    }

    @Test
    fun `beds that are apart or only share a corner have no seam`() {
        assertNull(seam(bedAt(7, 5, rows = 3, columns = 2)))
        assertNull(seam(bedAt(6, 8, rows = 2, columns = 2)))
    }
}
