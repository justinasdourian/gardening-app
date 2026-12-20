package com.gardeningapp.ui.bed

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPlacement
import kotlin.test.assertEquals
import org.junit.Test

class PlantingNudgeTest {
    private val upright = Bed(1, "Bed", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
    private val area = BedArea(96, 96, 96, 96)

    @Test
    fun `each move steps one inch as seen`() {
        assertEquals(area.copy(top = 88), PlantingNudge.MoveUp.applyTo(area, upright, emptyList()))
        assertEquals(area.copy(top = 104), PlantingNudge.MoveDown.applyTo(area, upright, emptyList()))
        assertEquals(area.copy(left = 88), PlantingNudge.MoveLeft.applyTo(area, upright, emptyList()))
        assertEquals(area.copy(left = 104), PlantingNudge.MoveRight.applyTo(area, upright, emptyList()))
    }

    @Test
    fun `moves follow a turned bed as it is drawn`() {
        for (turns in 1..3) {
            val turned = upright.copy(placement = BedPlacement(0, 0, turns))
            val before = BedAreas.toView(area, turned)

            val moved = PlantingNudge.MoveRight.applyTo(area, turned, emptyList())

            val after = BedAreas.toView(moved, turned)
            assertEquals(before.copy(left = before.left + 8), after, "$turns turns")
        }
    }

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

        assertEquals(corner, PlantingNudge.MoveUp.applyTo(corner, upright, emptyList()))
        assertEquals(corner, PlantingNudge.MoveLeft.applyTo(corner, upright, emptyList()))
        assertEquals(corner, PlantingNudge.Wider.applyTo(corner, upright, listOf(next)))
    }

    @Test
    fun `narrowing stops at the two inch minimum`() {
        val thin = BedArea(0, 0, BedArea.MIN_SIDE, 96)

        assertEquals(thin, PlantingNudge.Narrower.applyTo(thin, upright, emptyList()))
    }
}
