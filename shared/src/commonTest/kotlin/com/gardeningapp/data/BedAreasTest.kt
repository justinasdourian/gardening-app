package com.gardeningapp.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BedAreasTest {
    /** A 4 by 8 foot bed, 384 wide and 768 tall. */
    private val bed = BedArea.bed(rowCount = 8, columnCount = 4)
    private val reach = 24
    private val foot = BedArea.UNITS_PER_FOOT

    @Test
    fun `areas that only share an edge do not overlap`() {
        val left = BedArea(0, 0, 96, 96)

        assertFalse(BedAreas.overlaps(left, BedArea(96, 0, 96, 96)))
        assertFalse(BedAreas.overlaps(left, BedArea(0, 96, 96, 96)))
        assertTrue(BedAreas.overlaps(left, BedArea(95, 0, 96, 96)))
        assertTrue(BedAreas.overlaps(left, BedArea(10, 10, 20, 20)))
    }

    @Test
    fun `an area fits only when wholly inside the bed`() {
        assertTrue(BedAreas.fits(BedArea(0, 0, 384, 768), bed))
        assertFalse(BedAreas.fits(BedArea(300, 0, 96, 96), bed))
        assertFalse(BedAreas.fits(BedArea(-1, 0, 96, 96), bed))
        assertFalse(BedAreas.fits(BedArea(0, 700, 96, 96), bed))
    }

    @Test
    fun `a quick tap makes a foot centered on the tap`() {
        assertEquals(BedArea(152, 252, foot, foot), BedAreas.spotAt(BedPoint(200, 300), bed, emptyList(), 0))
    }

    @Test
    fun `a quick tap near the bed edge shifts the foot inside`() {
        assertEquals(BedArea(0, 0, foot, foot), BedAreas.spotAt(BedPoint(5, 5), bed, emptyList(), 0))
        assertEquals(BedArea(288, 672, foot, foot), BedAreas.spotAt(BedPoint(380, 760), bed, emptyList(), 0))
    }

    @Test
    fun `a quick tap beside a neighbor is trimmed to stay off it`() {
        val neighbor = BedArea(0, 0, 96, 96)

        val area = BedAreas.spotAt(BedPoint(130, 48), bed, listOf(neighbor), 0)

        assertEquals(BedArea(96, 0, 82, 96), area)
    }

    @Test
    fun `a quick tap with a neighbor on a diagonal trims the side that keeps more`() {
        val neighbor = BedArea(0, 0, 96, 96)

        val area = BedAreas.spotAt(BedPoint(120, 120), bed, listOf(neighbor), 0)

        assertEquals(BedArea(96, 72, 72, 96), area)
    }

    @Test
    fun `a quick tap that leaves under 2 inches is null`() {
        val neighbors = listOf(BedArea(0, 0, 384, 300), BedArea(0, 308, 384, 460))

        assertNull(BedAreas.spotAt(BedPoint(200, 304), bed, neighbors, 0))
        assertNull(BedAreas.spotAt(BedPoint(50, 50), bed, listOf(BedArea(0, 0, 96, 96)), 0))
    }

    @Test
    fun `a quick tap's edges within reach snap flush to the bed and to a neighbor`() {
        val neighbor = BedArea(200, 0, 96, 768)

        val area = BedAreas.spotAt(BedPoint(60, 300), bed, listOf(neighbor), reach)

        // The left edge is 12 units from the bed's, the right 92 units from the neighbor's.
        assertEquals(BedArea(0, 252, 108, foot), area)
        assertEquals(BedArea(104, 252, foot, foot), BedAreas.spotAt(BedPoint(152, 300), bed, listOf(neighbor), 0))
        assertEquals(BedArea(86, 252, 114, foot), BedAreas.spotAt(BedPoint(134, 300), bed, listOf(neighbor), reach))
    }

    @Test
    fun `the first open spot is the first free whole foot in reading order`() {
        val others = listOf(BedArea(0, 0, 96, 96), BedArea(96, 0, 96, 96))

        assertEquals(BedArea(0, 0, foot, foot), BedAreas.firstOpenSpot(bed, emptyList()))
        assertEquals(BedArea(192, 0, foot, foot), BedAreas.firstOpenSpot(bed, others))
        assertEquals(BedArea(0, 96, foot, foot), BedAreas.firstOpenSpot(bed, others + BedArea(192, 0, 192, 96)))
    }

    @Test
    fun `a full bed has no open spot`() {
        assertNull(BedAreas.firstOpenSpot(bed, listOf(bed)))
        assertNull(BedAreas.firstOpenSpot(BedArea.bed(1, 1), listOf(BedArea(10, 10, 20, 20))))
    }

    @Test
    fun `resizing an edge stops at the 2 inch minimum`() {
        val area = BedArea(100, 100, 96, 96)

        assertEquals(BedArea(100, 100, 16, 96), BedAreas.resize(area, AreaEdge.Right, 0, bed, emptyList(), 0))
        assertEquals(BedArea(180, 100, 16, 96), BedAreas.resize(area, AreaEdge.Left, 500, bed, emptyList(), 0))
        assertEquals(BedArea(100, 100, 96, 16), BedAreas.resize(area, AreaEdge.Bottom, 0, bed, emptyList(), 0))
        assertEquals(BedArea(100, 180, 96, 16), BedAreas.resize(area, AreaEdge.Top, 500, bed, emptyList(), 0))
    }

    @Test
    fun `resizing stops at the bed edge and at neighbors`() {
        val area = BedArea(100, 100, 96, 96)
        val neighbor = BedArea(250, 0, 50, 300)

        assertEquals(BedArea(0, 100, 196, 96), BedAreas.resize(area, AreaEdge.Left, -50, bed, emptyList(), 0))
        assertEquals(BedArea(100, 100, 150, 96), BedAreas.resize(area, AreaEdge.Right, 400, bed, listOf(neighbor), 0))
        assertEquals(BedArea(100, 100, 96, 668), BedAreas.resize(area, AreaEdge.Bottom, 900, bed, emptyList(), 0))
    }

    @Test
    fun `a resized edge snaps flush within reach`() {
        val area = BedArea(100, 100, 96, 96)

        assertEquals(370, BedAreas.resize(area, AreaEdge.Right, 370, bed, emptyList(), 0).right)
        assertEquals(384, BedAreas.resize(area, AreaEdge.Right, 370, bed, emptyList(), reach).right)
    }

    @Test
    fun `a touch on a planting hits it and a near miss hits the nearest target`() {
        val small = BedArea(100, 100, 20, 20)
        val other = BedArea(300, 100, 20, 20)
        val areas = listOf(small, other)

        assertEquals(0, BedAreas.hit(BedPoint(110, 110), areas, target = 100))
        assertEquals(0, BedAreas.hit(BedPoint(150, 110), areas, target = 100))
        assertEquals(1, BedAreas.hit(BedPoint(260, 110), areas, target = 100))
        assertNull(BedAreas.hit(BedPoint(200, 600), areas, target = 100))
        assertNull(BedAreas.hit(BedPoint(150, 110), areas, target = 20))
    }

    @Test
    fun `the planting under the touch wins over a neighbor's larger target`() {
        val under = BedArea(100, 100, 20, 20)
        val neighbor = BedArea(125, 100, 20, 20)

        assertEquals(1, BedAreas.hit(BedPoint(119, 110), listOf(neighbor, under), target = 96))
    }

    @Test
    fun `an area drawn in a turned bed maps back to the bed in every turn`() {
        val area = BedArea(24, 48, 120, 72)
        for (turns in 0..3) {
            val turned = Bed(1, "Bed", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0, turns))

            val view = BedAreas.toView(area, turned)

            assertEquals(area, BedAreas.toBed(view, turned), "$turns turns")
            assertTrue(
                BedAreas.fits(view, BedArea.bed(turned.footprint.height, turned.footprint.width)),
                "$turns turns",
            )
        }
    }

    @Test
    fun `a quarter turn moves the top left corner to the top right`() {
        val turned = Bed(1, "Bed", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0, quarterTurns = 1))

        assertEquals(BedArea(672, 0, 96, 96), BedAreas.toView(BedArea.foot(0, 0), turned))
    }

    @Test
    fun `a handle holds a touch near the middle of its side even outside the area`() {
        val area = BedArea(0, 0, 384, 384)

        assertEquals(AreaEdge.Left, BedAreas.handleAt(BedPoint(0, 192), area, target = 96))
        assertEquals(AreaEdge.Left, BedAreas.handleAt(BedPoint(-40, 200), area, target = 96))
        assertEquals(AreaEdge.Right, BedAreas.handleAt(BedPoint(384, 192), area, target = 96))
        assertEquals(AreaEdge.Top, BedAreas.handleAt(BedPoint(192, 0), area, target = 96))
        assertEquals(AreaEdge.Bottom, BedAreas.handleAt(BedPoint(192, 400), area, target = 96))
        assertNull(BedAreas.handleAt(BedPoint(192, 192), area, target = 96))
        assertNull(BedAreas.handleAt(BedPoint(20, 20), area, target = 96))
    }

    @Test
    fun `the middle and corners of a small planting still move it`() {
        val small = BedArea(96, 96, 96, 96)

        assertNull(BedAreas.handleAt(BedPoint(144, 144), small, target = 150))
        assertNull(BedAreas.handleAt(BedPoint(100, 100), small, target = 150))
        assertEquals(AreaEdge.Right, BedAreas.handleAt(BedPoint(192, 144), small, target = 150))
    }

    @Test
    fun `the nearer handle wins where two reach the same touch`() {
        val thin = BedArea(0, 0, 60, 60)

        assertEquals(AreaEdge.Top, BedAreas.handleAt(BedPoint(30, 4), thin, target = 96))
        assertEquals(AreaEdge.Left, BedAreas.handleAt(BedPoint(4, 30), thin, target = 96))
    }

    @Test
    fun `a side as drawn is the matching side of the area in every turn`() {
        val area = BedArea(24, 48, 120, 72)
        for (turns in 0..3) {
            val turned = Bed(1, "Bed", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0, turns))
            val before = BedAreas.toView(area, turned)
            for (viewEdge in AreaEdge.entries) {
                val edge = BedAreas.toBedEdge(viewEdge, turned)
                val inward = when (edge) {
                    AreaEdge.Left -> area.copy(left = area.left + 16, width = area.width - 16)
                    AreaEdge.Top -> area.copy(top = area.top + 16, height = area.height - 16)
                    AreaEdge.Right -> area.copy(width = area.width - 16)
                    AreaEdge.Bottom -> area.copy(height = area.height - 16)
                }

                val after = BedAreas.toView(inward, turned)

                val moved = AreaEdge.entries.filter { sideOf(before, it) != sideOf(after, it) }
                assertEquals(listOf(viewEdge), moved, "$viewEdge with $turns turns")
            }
        }
    }

    @Test
    fun `lift keeps the size and holds the planting inside the bed`() {
        val lifted = BedAreas.lift(BedArea(0, 0, 96, 192), BedPoint(-50, 900), bed, emptyList(), reach)

        assertEquals(BedArea(0, 8 * foot - 192, 96, 192), lifted?.area)
        assertEquals(true, lifted?.fits)
    }

    @Test
    fun `lift pulls either side flush to a neighbor within reach`() {
        val neighbor = listOf(BedArea(192, 0, 96, 96))
        val size = BedArea(0, 0, 96, 96)

        val before = BedAreas.lift(size, BedPoint(84, 0), bed, neighbor, reach)
        val after = BedAreas.lift(size, BedPoint(300, 0), bed, neighbor, reach)

        assertEquals(96, before?.area?.left)
        assertEquals(288, after?.area?.left)
    }

    @Test
    fun `lift reports no fit over a neighbor and never slides around it`() {
        val neighbor = listOf(BedArea(96, 96, 96, 96))

        val lifted = BedAreas.lift(BedArea(0, 0, 96, 96), BedPoint(130, 130), bed, neighbor, reach)

        assertEquals(BedArea(130, 130, 96, 96), lifted?.area)
        assertEquals(false, lifted?.fits)
    }

    @Test
    fun `lift does not snap a planting that fits onto a corner neighbor`() {
        val corner = listOf(BedArea(0, 0, 32, 32))

        val lifted = BedAreas.lift(BedArea(0, 0, foot, foot), BedPoint(40, 40), bed, corner, reach = 48)

        assertEquals(LiftedArea(BedArea(40, 40, foot, foot), fits = true), lifted)
    }

    @Test
    fun `lift has nowhere to put a planting wider than the bed`() {
        assertNull(BedAreas.lift(BedArea(0, 0, 500, 96), BedPoint(0, 0), bed, emptyList(), reach))
    }

    @Test
    fun `firstFit finds the first open place in reading order`() {
        val others = listOf(BedArea(0, 0, 100, 96))

        assertEquals(BedArea(104, 0, 96, 96), BedAreas.firstFit(96, 96, bed, others))
        assertNull(BedAreas.firstFit(96, 96, bed, listOf(bed)))
        assertNull(BedAreas.firstFit(500, 96, bed, emptyList()))
    }

    private fun sideOf(area: BedArea, edge: AreaEdge) = when (edge) {
        AreaEdge.Left -> area.left
        AreaEdge.Top -> area.top
        AreaEdge.Right -> area.right
        AreaEdge.Bottom -> area.bottom
    }
}
