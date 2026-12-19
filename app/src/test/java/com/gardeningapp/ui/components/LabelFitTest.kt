package com.gardeningapp.ui.components

import kotlin.test.assertEquals
import org.junit.Test

class LabelFitTest {
    private fun choose(areaWidth: Float, areaHeight: Float = 40f) =
        LabelFit.choose(areaWidth, areaHeight, padding = 4f, lineHeight = 14f, fullWidth = 100f, cropWidth = 50f)

    @Test
    fun `a wide area shows the crop and variety`() {
        assertEquals(LabelChoice.CropAndVariety, choose(areaWidth = 120f))
    }

    @Test
    fun `a narrower area falls back to the crop alone`() {
        assertEquals(LabelChoice.CropOnly, choose(areaWidth = 80f))
    }

    @Test
    fun `an area too narrow for the crop shows no label`() {
        assertEquals(LabelChoice.None, choose(areaWidth = 40f))
    }

    @Test
    fun `an area too short for a line of text shows no label`() {
        assertEquals(LabelChoice.None, choose(areaWidth = 400f, areaHeight = 20f))
    }

    @Test
    fun `the padding counts on both sides`() {
        assertEquals(LabelChoice.CropAndVariety, choose(areaWidth = 108f))
        assertEquals(LabelChoice.CropOnly, choose(areaWidth = 107f))
    }
}
