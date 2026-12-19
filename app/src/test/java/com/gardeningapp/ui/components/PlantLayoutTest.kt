package com.gardeningapp.ui.components

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.junit.Test

class PlantLayoutTest {
    @Test
    fun `one plant fills the smaller side of the area`() {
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
                    it.x - layout.cell / 2 >= -0.01f && it.x + layout.cell / 2 <= width + 0.01f
                },
            )
            assertTrue(
                layout.centers.all {
                    it.y - layout.cell / 2 >= -0.01f && it.y + layout.cell / 2 <= height + 0.01f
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
}
