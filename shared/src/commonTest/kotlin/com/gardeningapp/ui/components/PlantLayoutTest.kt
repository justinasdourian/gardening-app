package com.gardeningapp.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PlantLayoutTest {
    @Test
    fun `marks near an icon are cleared and the rest stay`() {
        val layout = PlantLayout.of(count = 9, width = 30f, height = 30f)

        val left = layout.clearOf(PlantCenter(15f, 15f), distance = 11f)

        // The middle and its four neighbors are within reach; the corners are not.
        assertEquals(4, left.size)
    }

    @Test
    fun `one plant has the whole area drawn to its smaller side`() {
        val layout = PlantLayout.of(count = 1, width = 300f, height = 100f)

        assertEquals(100f, layout.cell)
        assertEquals(listOf(PlantCenter(150f, 50f)), layout.centers)
    }

    @Test
    fun `two plants in a wide area sit side by side`() {
        val layout = PlantLayout.of(count = 2, width = 200f, height = 100f)

        assertEquals(100f, layout.cell)
        assertEquals(listOf(PlantCenter(50f, 50f), PlantCenter(150f, 50f)), layout.centers)
    }

    @Test
    fun `two plants in a tall area sit one above the other`() {
        val layout = PlantLayout.of(count = 2, width = 100f, height = 200f)

        assertEquals(100f, layout.cell)
        assertEquals(listOf(PlantCenter(50f, 50f), PlantCenter(50f, 150f)), layout.centers)
    }

    @Test
    fun `four plants in a long thin area reach both ends of it`() {
        val layout = PlantLayout.of(count = 4, width = 100f, height = 800f)

        assertEquals(listOf(100f, 300f, 500f, 700f), layout.centers.map { it.y })
        assertEquals(100f, layout.cell)
        assertEquals(200f, layout.cellHeight)
    }

    @Test
    fun `six plants fit the largest even grid and a short row is centered`() {
        val wide = PlantLayout.of(count = 6, width = 300f, height = 200f)
        val seven = PlantLayout.of(count = 7, width = 300f, height = 200f)

        assertEquals(100f, wide.cell)
        assertEquals(6, wide.centers.size)
        assertEquals(setOf(50f, 150f, 250f), wide.centers.map { it.x }.toSet())
        // The three plants of the short last row are centered under the four above.
        assertEquals(150f, seven.centers.takeLast(3).map { it.x }.average().toFloat())
    }

    @Test
    fun `forty plants stay inside a wide and a tall area`() {
        for ((width, height) in listOf(400f to 100f, 100f to 400f)) {
            val layout = PlantLayout.of(count = 40, width = width, height = height)

            assertEquals(40, layout.centers.size)
            assertTrue(
                layout.centers.all {
                    it.x - layout.cellWidth / 2 >= -0.01f && it.x + layout.cellWidth / 2 <= width + 0.01f
                },
            )
            assertTrue(
                layout.centers.all {
                    it.y - layout.cellHeight / 2 >= -0.01f && it.y + layout.cellHeight / 2 <= height + 0.01f
                },
            )
        }
    }

    @Test
    fun `a huge count is capped so drawing stays cheap`() {
        assertEquals(PlantLayout.MAX_LAID_OUT, PlantLayout.of(count = 5_000, width = 100f, height = 100f).centers.size)
    }

    @Test
    fun `a planting with no plants is not laid out`() {
        assertFailsWith<IllegalArgumentException> { PlantLayout.of(count = 0, width = 10f, height = 10f) }
    }

    @Test
    fun `the middle plant of a row of four is one of the inner two not the area's center`() {
        val layout = PlantLayout.of(count = 4, width = 400f, height = 100f)

        val middle = layout.middleIndex(width = 400f, height = 100f)

        assertEquals(1, middle)
        assertEquals(PlantCenter(150f, 50f), layout.centers[middle])
    }
}
