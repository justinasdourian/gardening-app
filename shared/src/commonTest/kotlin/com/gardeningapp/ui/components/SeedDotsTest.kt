package com.gardeningapp.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SeedDotsTest {
    private val cells = (0 until 100).flatMap { x -> (0 until 100).map { y -> x to y } }

    @Test
    fun `a cell of a bed always has its dot in the same place`() {
        assertEquals(SeedDots.position(1, 12, 30), SeedDots.position(1, 12, 30))
        assertTrue(SeedDots.position(1, 12, 30) != SeedDots.position(2, 12, 30))
    }

    @Test
    fun `dots stay in the middle of their cell so they are spread evenly`() {
        val inset = 0.15f * SeedDots.CELL_UNITS

        for ((x, y) in cells) {
            val dot = SeedDots.position(1, x, y)

            assertTrue(dot.x - x * SeedDots.CELL_UNITS in inset..SeedDots.CELL_UNITS - inset)
            assertTrue(dot.y - y * SeedDots.CELL_UNITS in inset..SeedDots.CELL_UNITS - inset)
        }
    }

    @Test
    fun `every cell keeps its dot until cells get small then they thin with the square of the zoom`() {
        assertEquals(1f, SeedDots.share(cellPx = 20f, fullPx = 6f))
        assertEquals(1f, SeedDots.share(cellPx = 6f, fullPx = 6f))
        assertEquals(0.25f, SeedDots.share(cellPx = 3f, fullPx = 6f))

        val kept = cells.count { (x, y) -> SeedDots.isKept(1, x, y, share = 0.25f) }

        assertTrue(kept in 2200..2800, "kept $kept of ${cells.size}")
    }

    @Test
    fun `a dot that survives more thinning also survives less`() {
        val few = cells.filter { (x, y) -> SeedDots.isKept(1, x, y, share = 0.1f) }

        assertTrue(few.all { (x, y) -> SeedDots.isKept(1, x, y, share = 0.5f) })
    }
}
