package com.gardeningapp.ui.planting

import com.gardeningapp.data.Planting
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class PlantingDisplayTest {
    private val today = LocalDate.of(2026, 12, 5)

    private fun planting(plantedDate: LocalDate) = Planting(
        id = 1,
        bedId = 1,
        row = 2,
        column = 3,
        cropId = 1,
        cropName = "Garlic",
        variety = null,
        plantCount = 1,
        plantedDate = plantedDate,
        removedDate = null,
        notes = null,
        isCanceled = false,
    )

    @Test
    fun `only plantings dated after today are planned`() {
        assertFalse(planting(today.minusDays(3)).isPlanned(today))
        assertFalse(planting(today).isPlanned(today))
        assertTrue(planting(today.plusDays(1)).isPlanned(today))
    }

    @Test
    fun `the initial is the first letter of the trimmed name, uppercased`() {
        assertEquals("G", cropInitial("garlic"))
        assertEquals("S", cropInitial("  sugar snap peas"))
        assertEquals("", cropInitial(" "))
    }

    @Test
    fun `days between counts whole calendar days in either direction`() {
        assertEquals(46, daysBetween(LocalDate.of(2026, 10, 20), today))
        assertEquals(-46, daysBetween(today, LocalDate.of(2026, 10, 20)))
    }

    @Test
    fun `removal defaults to today for a planting in the ground`() {
        assertEquals(today, defaultRemovalDate(planting(today.minusDays(40)), today))
    }

    @Test
    fun `removal defaults to the planned date for a planned planting`() {
        val planned = today.plusDays(70)

        assertEquals(planned, defaultRemovalDate(planting(planned), today))
    }

    @Test
    fun `a planting's square is its bed, row and column`() {
        assertEquals(Square(bedId = 1, row = 2, column = 3), planting(today).square)
    }
}
