package com.gardeningapp.ui.yard

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DragZoomFactorTest {
    @Test
    fun `dragging down zooms in and up zooms out`() {
        assertTrue(dragZoomFactor(deltaY = 30f, pixelsPerDoubling = 100f) > 1f)
        assertTrue(dragZoomFactor(deltaY = -30f, pixelsPerDoubling = 100f) < 1f)
    }

    @Test
    fun `no movement changes nothing and a full distance doubles or halves`() {
        assertEquals(1f, dragZoomFactor(deltaY = 0f, pixelsPerDoubling = 100f))
        assertEquals(2f, dragZoomFactor(deltaY = 100f, pixelsPerDoubling = 100f), absoluteTolerance = 0.001f)
        assertEquals(0.5f, dragZoomFactor(deltaY = -100f, pixelsPerDoubling = 100f), absoluteTolerance = 0.001f)
    }
}
