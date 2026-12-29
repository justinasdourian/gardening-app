package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import kotlin.test.Test
import kotlin.test.assertEquals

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
    fun `each move shifts the planting by an inch`() {
        assertEquals(area.copy(top = 88), PlantingNudge.MoveUp.applyTo(area, upright, emptyList()))
        assertEquals(area.copy(top = 104), PlantingNudge.MoveDown.applyTo(area, upright, emptyList()))
        assertEquals(area.copy(left = 88), PlantingNudge.MoveLeft.applyTo(area, upright, emptyList()))
        assertEquals(area.copy(left = 104), PlantingNudge.MoveRight.applyTo(area, upright, emptyList()))
    }

    @Test
    fun `moves follow the bed as it is drawn when it is turned`() {
        val turned = upright.copy(placement = BedPlacement(0, 0, quarterTurns = 1))

        // Turned a quarter clockwise, up on the map is toward the bed's left side.
        assertEquals(area.copy(left = 88), PlantingNudge.MoveUp.applyTo(area, turned, emptyList()))
    }

    @Test
    fun `a move into a neighbor or past the edge leaves the area as it is`() {
        val corner = BedArea(0, 0, 96, 96)
        val next = BedArea(96, 0, 96, 96)

        assertEquals(corner, PlantingNudge.MoveRight.applyTo(corner, upright, listOf(next)))
        assertEquals(corner, PlantingNudge.MoveUp.applyTo(corner, upright, emptyList()))
    }

    @Test
    fun `narrowing stops at the two inch minimum`() {
        val thin = BedArea(0, 0, BedArea.MIN_SIDE, 96)

        assertEquals(thin, PlantingNudge.Narrower.applyTo(thin, upright, emptyList()))
    }

    @Test
    fun `resizing follows a turned bed as it is drawn`() {
        val turned = upright.copy(placement = BedPlacement(0, 0, quarterTurns = 1))

        // Wider on the map is longer in the bed's own terms.
        assertEquals(area.copy(top = 88, height = 104), PlantingNudge.Wider.applyTo(area, turned, emptyList()))
    }
}
