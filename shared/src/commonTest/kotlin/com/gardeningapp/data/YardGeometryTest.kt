package com.gardeningapp.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class YardGeometryTest {
    private val sizes = listOf(1 to 1, 3 to 6, 4 to 8, 10 to 10)

    @Test
    fun `an 8 row by 4 column bed stands upright and sideways swaps its sides`() {
        val upright = YardGeometry.footprint(8, 4, BedPlacement(2, 3, 0))
        val sideways = YardGeometry.footprint(8, 4, BedPlacement(2, 3, 1))

        assertEquals(YardRect(2, 3, 6, 11), upright)
        assertEquals(YardRect(2, 3, 10, 7), sideways)
        assertEquals(upright, YardGeometry.footprint(8, 4, BedPlacement(2, 3, 2)))
        assertEquals(sideways, YardGeometry.footprint(8, 4, BedPlacement(2, 3, 3)))
    }

    @Test
    fun `squares land on yard cells inside the footprint and map back in every turn`() {
        for ((rows, columns) in sizes) {
            for (turns in 0..3) {
                val placement = BedPlacement(-2, 5, turns)
                val bed = Bed(1, "Bed", rows, columns, placement)
                val footprint = YardGeometry.footprint(rows, columns, placement)
                val cells = mutableSetOf<YardCell>()

                for (row in 0 until rows) {
                    for (column in 0 until columns) {
                        val cell = YardGeometry.footToYardCell(bed, BedArea.foot(row, column))
                        cells += cell
                        assertTrue(
                            cell.x in footprint.left until footprint.right &&
                                cell.y in footprint.top until footprint.bottom,
                        )
                        assertEquals(
                            BedArea.foot(row, column),
                            YardGeometry.yardCellToFoot(bed, cell),
                        )
                    }
                }

                assertEquals(rows * columns, cells.size, "$rows x $columns at $turns turns covers each cell once")
            }
        }
    }

    @Test
    fun `a quarter turn clockwise moves the top left square to the top right`() {
        val bed = Bed(1, "Bed", 8, 4, BedPlacement(0, 0, 1))
        val cell = YardGeometry.footToYardCell(bed, BedArea.foot(row = 0, column = 0))

        assertEquals(YardCell(7, 0), cell)
    }

    @Test
    fun `cells outside the bed are not squares`() {
        assertNull(YardGeometry.yardCellToFoot(Bed(1, "Bed", 8, 4, BedPlacement(0, 0, 0)), YardCell(4, 0)))
        assertNull(YardGeometry.yardCellToFoot(Bed(1, "Bed", 8, 4, BedPlacement(0, 0, 1)), YardCell(0, 4)))
    }

    @Test
    fun `rotating four times returns to the start and two turns of an odd difference bed do not drift`() {
        for ((rows, columns) in sizes) {
            var placement = BedPlacement(7, -3, 0)
            val twice = YardGeometry.rotateClockwise(
                rows,
                columns,
                YardGeometry.rotateClockwise(rows, columns, placement),
            )

            repeat(4) { placement = YardGeometry.rotateClockwise(rows, columns, placement) }

            assertEquals(BedPlacement(7, -3, 0), placement)
            assertEquals(BedPlacement(7, -3, 2), twice)
        }
    }

    @Test
    fun `rotating keeps a bed centered on the same point`() {
        val turned = YardGeometry.rotateClockwise(4, 8, BedPlacement(0, 0, 0))

        assertEquals(BedPlacement(2, -2, 1), turned)
    }

    @Test
    fun `rectangles that share an edge do not overlap but interiors that intersect do`() {
        val bed = YardRect(0, 0, 4, 8)

        assertFalse(bed.overlaps(YardRect(4, 0, 8, 8)))
        assertFalse(bed.overlaps(YardRect(0, 8, 4, 12)))
        assertTrue(bed.overlaps(YardRect(3, 7, 7, 11)))
        assertTrue(bed.overlaps(YardRect(1, 1, 2, 2)))
    }

    @Test
    fun `a new bed goes right at the target when the yard is empty`() {
        val placement = YardGeometry.findOpenPlacement(4, 8, YardCell(10, 10), emptyList())

        assertEquals(BedPlacement(8, 6), placement)
    }

    @Test
    fun `an open placement keeps a one foot gap from every bed and is deterministic`() {
        val occupied = listOf(YardRect(0, 0, 4, 8), YardRect(5, 0, 9, 8), YardRect(0, 9, 10, 10))

        val first = YardGeometry.findOpenPlacement(4, 8, YardCell(2, 4), occupied)
        val second = YardGeometry.findOpenPlacement(4, 8, YardCell(2, 4), occupied)

        assertEquals(first, second)
        val footprint = YardGeometry.footprint(8, 4, first)
        assertTrue(occupied.none { it.inflate(1).overlaps(footprint) })
    }

    @Test
    fun `twenty big beds still leave room`() {
        val occupied = (0 until 19).map { YardRect(it * 11, 0, it * 11 + 10, 10) }

        val placement = YardGeometry.findOpenPlacement(10, 10, YardCell(0, 0), occupied)

        assertNotNull(placement)
        assertTrue(occupied.none { it.overlaps(YardGeometry.footprint(10, 10, placement)) })
    }
}
