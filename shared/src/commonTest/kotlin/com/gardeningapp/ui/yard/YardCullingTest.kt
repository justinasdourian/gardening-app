package com.gardeningapp.ui.yard

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class YardCullingTest {
    private fun isShown(x: Int, y: Int) = isInView(IntRect(IntOffset(x, y), IntSize(100, 100)), IntSize(400, 800), 48)

    @Test
    fun `a bed straddling any edge of the map is drawn`() {
        assertTrue(isShown(-50, 300))
        assertTrue(isShown(350, 300))
        assertTrue(isShown(150, -50))
        assertTrue(isShown(150, 750))
    }

    @Test
    fun `a bed just outside any edge is still drawn and for its name tag and outline`() {
        assertTrue(isShown(-147, 300))
        assertTrue(isShown(447, 300))
        assertTrue(isShown(150, -147))
        assertTrue(isShown(150, 847))
    }

    @Test
    fun `a bed past the margin on any side is not drawn`() {
        assertFalse(isShown(-148, 300))
        assertFalse(isShown(448, 300))
        assertFalse(isShown(150, -148))
        assertFalse(isShown(150, 848))
    }
}
