package com.gardeningapp.ui.theme

import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.Test

class GardenColorsTest {
    private val colors = DefaultGardenColors

    @Test
    fun `the first eight crops each get their own tint`() {
        val tints = (1L..8L).map { colors.cropTint(it) }

        assertEquals(8, tints.toSet().size)
    }

    @Test
    fun `tints wrap around after the palette runs out`() {
        assertEquals(colors.cropTint(1), colors.cropTint(9))
        assertNotEquals(colors.cropTint(1), colors.cropTint(10))
    }
}
