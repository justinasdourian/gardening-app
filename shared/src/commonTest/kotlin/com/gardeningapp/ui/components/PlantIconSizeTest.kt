package com.gardeningapp.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlantIconSizeTest {
    @Test
    fun `a narrow sown row with no label shows an icon no wider than itself`() {
        assertEquals(14f, PlantIconSize.sown(shorterSide = 20f, hasLabel = false, dp = 1f))
        assertEquals(9f, PlantIconSize.sown(shorterSide = 9f, hasLabel = false, dp = 1f))
    }

    @Test
    fun `sown and planted plantings of one size keep or lose the icon together`() {
        for (room in 1..100) {
            val side = room.toFloat()

            val sown = PlantIconSize.sown(side, hasLabel = true, dp = 1f)
            val planted = PlantIconSize.each(side, hasLabel = true, dp = 1f)

            assertEquals(room >= 10, sown > 0f, "sown at $room")
            assertEquals(room >= 10, planted > 0f, "planted at $room")
            assertTrue(sown <= side && planted <= side, "$room")
        }
    }

    @Test
    fun `a roomy sown planting keeps its usual icon`() {
        assertEquals(36f, PlantIconSize.sown(shorterSide = 60f, hasLabel = false, dp = 1f))
    }

    @Test
    fun `a plant's icon fills a small cell without outgrowing it`() {
        assertEquals(14f, PlantIconSize.each(cell = 20f, hasLabel = true, dp = 1f))
        assertEquals(31f, PlantIconSize.each(cell = 50f, hasLabel = true, dp = 1f))
        assertEquals(10f, PlantIconSize.each(cell = 10f, hasLabel = false, dp = 1f))
        assertEquals(5f, PlantIconSize.each(cell = 5f, hasLabel = false, dp = 1f))
    }

    @Test
    fun `icons under 10 dp are left out under a label`() {
        assertEquals(10f, PlantIconSize.each(cell = 10f, hasLabel = true, dp = 1f))
        assertEquals(0f, PlantIconSize.each(cell = 9f, hasLabel = true, dp = 1f))
        assertEquals(0f, PlantIconSize.amongDots(shorterSide = 9f, hasLabel = true, dp = 1f))
    }

    @Test
    fun `the icon among dots never outgrows its planting`() {
        assertEquals(10f, PlantIconSize.amongDots(shorterSide = 10f, hasLabel = false, dp = 1f))
        assertEquals(10f, PlantIconSize.amongDots(shorterSide = 10f, hasLabel = true, dp = 1f))
        assertEquals(14f, PlantIconSize.amongDots(shorterSide = 20f, hasLabel = false, dp = 1f))
    }
}
