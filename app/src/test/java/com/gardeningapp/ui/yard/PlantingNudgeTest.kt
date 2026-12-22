package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import kotlin.test.assertEquals
import org.junit.Test

class PlantingNudgeTest {
    private val upright = Bed(1, "Bed", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
    private val area = BedArea(96, 96, 96, 96)

    @Test
    fun `each resize changes one side by an inch`() {
        assertEquals(area.copy(width = 88), PlantingNudge.Narrower.applyTo(area, upright, emptyList()))
        assertEquals(area.copy(width = 104), PlantingNudge.Wider.applyTo(area, upright, emptyList()))
        assertEquals(area.copy(height = 88), PlantingNudge.Shorter.applyTo(area, upright, emptyList()))
        assertEquals(area.copy(height = 104), PlantingNudge.Longer.applyTo(area, upright, emptyList()))
    }

    @Test
    fun `a step the bed edge or a neighbor blocks leaves the area as it is`() {
        val corner = BedArea(0, 0, 96, 96)
        val next = BedArea(96, 0, 96, 96)

        assertEquals(corner, PlantingNudge.Wider.applyTo(corner, upright, listOf(next)))
    }

    @Test
    fun `narrowing stops at the two inch minimum`() {
        val thin = BedArea(0, 0, BedArea.MIN_SIDE, 96)

        assertEquals(thin, PlantingNudge.Narrower.applyTo(thin, upright, emptyList()))
    }
}
