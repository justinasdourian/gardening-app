package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnedBedMoveTest {
    private val from = Bed(1, "From", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))

    /** A quarter turn, so it covers 8 by 4 feet of yard. */
    private val turned = Bed(2, "Turned", rowCount = 8, columnCount = 4, placement = BedPlacement(10, 0, 1))

    /** 1 foot wide and 2 long. */
    private val area = BedArea(0, 0, 96, 192)

    @Test
    fun `room in a turned bed keeps the planting's shape on the map`() {
        assertEquals(BedArea(0, 672, 192, 96), roomFor(area, from, turned, emptyList()))
    }

    @Test
    fun `dropping into a turned bed keeps the planting's shape on the map`() {
        val viewport = YardViewport().apply {
            resizeTo(IntSize(2000, 1000))
            showEmptyYard(100f)
            transformBy(Offset.Zero, -offset, 1f)
        }
        val drops = mutableListOf<Pair<Bed, BedArea>>()
        val session = LiftSession(
            viewport = viewport,
            magnetPx = 0f,
            slopPx = 0f,
            beds = { listOf(from, turned) },
            othersIn = { _, _ -> emptyList() },
            onDrop = { _, bed, dropped -> drops += bed to dropped },
            onBlocked = {},
        )

        session.start(Offset.Zero, LiftTarget(plantingId = 1, bed = from, area = area))
        session.update(Offset(1200f, 100f))
        session.drop()

        assertEquals(listOf(turned to BedArea(96, 480, 192, 96)), drops)
    }
}
