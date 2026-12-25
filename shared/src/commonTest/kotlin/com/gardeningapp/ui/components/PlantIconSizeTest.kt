package com.gardeningapp.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class PlantIconSizeTest {
    @Test
    fun `a narrow sown row with no label shows an icon no wider than itself`() {
        assertEquals(14f, PlantIconSize.sown(shorterSide = 20f, hasLabel = false, dp = 1f))
        assertEquals(9f, PlantIconSize.sown(shorterSide = 9f, hasLabel = false, dp = 1f))
    }

    @Test
    fun `a narrow sown body under a label has no icon`() {
        assertEquals(0f, PlantIconSize.sown(shorterSide = 20f, hasLabel = true, dp = 1f))
    }

    @Test
    fun `a roomy sown planting keeps its usual icon`() {
        assertEquals(36f, PlantIconSize.sown(shorterSide = 60f, hasLabel = false, dp = 1f))
    }

    @Test
    fun `a plant's icon under 14 dp is left out under a label`() {
        assertEquals(0f, PlantIconSize.each(cell = 20f, shorterSide = 20f, hasLabel = true, dp = 1f))
        assertEquals(31f, PlantIconSize.each(cell = 50f, shorterSide = 50f, hasLabel = true, dp = 1f))
    }

    @Test
    fun `a plant's icon with no label is at least 14 dp or the shorter side`() {
        assertEquals(14f, PlantIconSize.each(cell = 20f, shorterSide = 20f, hasLabel = false, dp = 1f))
        assertEquals(10f, PlantIconSize.each(cell = 10f, shorterSide = 10f, hasLabel = false, dp = 1f))
    }

    @Test
    fun `the icon among dots never outgrows an unlabeled planting`() {
        assertEquals(10f, PlantIconSize.amongDots(shorterSide = 10f, hasLabel = false, dp = 1f))
        assertEquals(14f, PlantIconSize.amongDots(shorterSide = 20f, hasLabel = false, dp = 1f))
    }
}
