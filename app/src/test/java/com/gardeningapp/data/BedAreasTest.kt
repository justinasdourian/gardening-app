package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class BedAreasTest {
    /** A 4 by 8 foot bed, 384 wide and 768 tall. */
    private val bed = BedArea.bed(rowCount = 8, columnCount = 4)
    private val reach = 24
    private val foot = BedArea.UNITS_PER_FOOT

    private fun draw(anchor: BedPoint, finger: BedPoint, others: List<BedArea> = emptyList(), reach: Int = 0) =
        BedAreas.draw(anchor, finger, bed, others, reach)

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
    fun `drawing from a point to a finger makes that rectangle`() {
        assertEquals(BedArea(100, 100, 200, 150), draw(BedPoint(100, 100), BedPoint(300, 250)))
        assertEquals(BedArea(100, 100, 200, 150), draw(BedPoint(300, 250), BedPoint(100, 100)))
    }

    @Test
    fun `a drawn rectangle stops at the bed edge`() {
        assertEquals(BedArea(200, 600, 184, 168), draw(BedPoint(200, 600), BedPoint(900, 900)))
    }

    @Test
    fun `a drawn edge within reach snaps flush to the bed edge but not beyond it`() {
        assertEquals(384, draw(BedPoint(100, 100), BedPoint(370, 300), reach = reach)?.right)
        assertEquals(370, draw(BedPoint(100, 100), BedPoint(370, 300), reach = 10)?.right)
    }

    @Test
    fun `a drawn edge within reach snaps flush to a neighbor`() {
        val neighbor = BedArea(200, 0, 96, 96)

        val area = draw(BedPoint(0, 0), BedPoint(180, 90), listOf(neighbor), reach)

        assertEquals(BedArea(0, 0, 200, 90), area)
    }

    @Test
    fun `a drawn rectangle stops at a neighbor by trimming the side that keeps more area`() {
        val neighbor = BedArea(200, 200, 96, 96)

        val trimmedAcross = draw(BedPoint(0, 0), BedPoint(300, 400), listOf(neighbor))
        val trimmedDown = draw(BedPoint(0, 0), BedPoint(380, 300), listOf(neighbor))

        assertEquals(BedArea(0, 0, 200, 400), trimmedAcross)
        assertEquals(BedArea(0, 0, 380, 200), trimmedDown)
    }

    @Test
    fun `a drawn rectangle under the minimum is null`() {
        assertNull(draw(BedPoint(100, 100), BedPoint(110, 300)))
        assertNull(draw(BedPoint(100, 100), BedPoint(100, 100)))
        assertEquals(BedArea(100, 100, 16, 16), draw(BedPoint(100, 100), BedPoint(116, 116)))
    }

    @Test
    fun `drawing from inside a planting is null`() {
        assertNull(draw(BedPoint(50, 50), BedPoint(300, 300), listOf(BedArea(0, 0, 96, 96))))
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
    fun `moving keeps the size and stays in the bed`() {
        val area = BedArea(100, 100, 96, 96)

        assertEquals(BedArea(150, 140, 96, 96), BedAreas.move(area, 50, 40, bed, emptyList(), 0))
        assertEquals(BedArea(0, 0, 96, 96), BedAreas.move(area, -500, -500, bed, emptyList(), 0))
        assertEquals(BedArea(288, 672, 96, 96), BedAreas.move(area, 900, 900, bed, emptyList(), 0))
    }

    @Test
    fun `moving slides along a neighbor one axis at a time`() {
        val area = BedArea(0, 200, 96, 96)
        val neighbor = BedArea(150, 150, 96, 150)

        val moved = BedAreas.move(area, 300, 40, bed, listOf(neighbor), 0)

        assertEquals(BedArea(54, 240, 96, 96), moved)
    }

    @Test
    fun `moving snaps flush to a neighbor only within reach`() {
        val neighbor = BedArea(200, 0, 96, 96)
        val area = BedArea(0, 0, 96, 96)

        assertEquals(104, BedAreas.move(area, 100, 0, bed, listOf(neighbor), reach).left)
        assertEquals(60, BedAreas.move(area, 60, 0, bed, listOf(neighbor), 10).left)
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
    fun `a touch on a planting hits it, and a near miss hits the nearest target`() {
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
    fun `a handle holds a touch near the middle of its side, even outside the area`() {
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
    fun `a step on the bed as drawn is the same step as seen in every turn`() {
        val area = BedArea(24, 48, 120, 72)
        for (turns in 0..3) {
            val turned = Bed(1, "Bed", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0, turns))
            val step = BedAreas.toBedStep(8, 0, turned)
            val down = BedAreas.toBedStep(0, 8, turned)

            val right = BedAreas.toView(area.copy(left = area.left + step.x, top = area.top + step.y), turned)
            val below = BedAreas.toView(area.copy(left = area.left + down.x, top = area.top + down.y), turned)

            val origin = BedAreas.toView(area, turned)
            assertEquals(origin.copy(left = origin.left + 8), right, "right, $turns turns")
            assertEquals(origin.copy(top = origin.top + 8), below, "down, $turns turns")
        }
    }

    private fun sideOf(area: BedArea, edge: AreaEdge) = when (edge) {
        AreaEdge.Left -> area.left
        AreaEdge.Top -> area.top
        AreaEdge.Right -> area.right
        AreaEdge.Bottom -> area.bottom
    }
}
