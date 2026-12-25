package com.gardeningapp.ui.planting

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class PlantingDisplayTest {
    private val today = LocalDate(2026, 12, 5)

    private fun planting(plantedDate: LocalDate) = Planting(
        id = 1,
        bedId = 1,
        area = BedArea.foot(row = 2, column = 3),
        cropId = 1,
        cropName = "Garlic",
        variety = null,
        sowing = Sowing.Planted,
        plantCount = 1,
        plantedDate = plantedDate,
        removedDate = null,
        notes = null,
        isCanceled = false,
        seedPacketId = null,
    )

    @Test
    fun `days between counts whole calendar days in either direction`() {
        assertEquals(46, daysBetween(LocalDate(2026, 10, 20), today))
        assertEquals(-46, daysBetween(today, LocalDate(2026, 10, 20)))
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
}
