package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import kotlin.test.assertEquals
import org.junit.Test

class SquareCenterTest {
    private val tall = Bed(1, "Tall", rowCount = 8, columnCount = 2, placement = BedPlacement(3, 1))

    @Test
    fun `squares are one foot each way, whatever the bed's shape or rotation`() {
        val wide = Bed(2, "Wide", rowCount = 3, columnCount = 6, placement = BedPlacement(0, 0))
        val turned = tall.copy(placement = BedPlacement(0, 0, quarterTurns = 1))

        for (bed in listOf(tall, wide, turned)) {
            assertEquals(Size(100f, 100f), squareBounds(bed, BedArea.foot(1, 1), zoom = 100f).size)
        }
    }

    @Test
    fun `a square is centered on its yard cell`() {
        assertEquals(Offset(350f, 150f), squareCenter(tall, BedArea.foot(0, 0), zoom = 100f))
        assertEquals(Offset(450f, 850f), squareCenter(tall, BedArea.foot(7, 1), zoom = 100f))
    }
}
