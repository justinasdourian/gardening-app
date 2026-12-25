package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals

class ExclusionBandTest {
    @Test
    fun `the band is centered on the planting and across the whole width`() {
        assertEquals(Rect(0f, 400f, 1000f, 600f), exclusionBand(1000f, 2000f, centerY = 500f, height = 200f))
    }

    @Test
    fun `the band stays inside the canvas at either end`() {
        assertEquals(Rect(0f, 0f, 1000f, 200f), exclusionBand(1000f, 2000f, centerY = 20f, height = 200f))
        assertEquals(Rect(0f, 1800f, 1000f, 2000f), exclusionBand(1000f, 2000f, centerY = 1990f, height = 200f))
    }

    @Test
    fun `a canvas shorter than the band is excluded whole`() {
        assertEquals(Rect(0f, 0f, 1000f, 150f), exclusionBand(1000f, 150f, centerY = 75f, height = 200f))
    }
}
