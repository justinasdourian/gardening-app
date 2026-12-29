package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals

class EdgeScrollTest {
    private val size = IntSize(400, 800)

    private fun scrollAt(x: Float, y: Float) = edgeScroll(Offset(x, y), size, edge = 32f, step = 8f)

    @Test
    fun `the middle of the map stays put`() {
        assertEquals(Offset.Zero, scrollAt(200f, 400f))
    }

    @Test
    fun `a finger near a side pans the map to show what is past it`() {
        assertEquals(Offset(8f, 0f), scrollAt(10f, 400f))
        assertEquals(Offset(-8f, 0f), scrollAt(390f, 400f))
        assertEquals(Offset(0f, 8f), scrollAt(200f, 10f))
        assertEquals(Offset(-8f, -8f), scrollAt(390f, 790f))
    }
}
