package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.YardRect
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class YardViewportTest {
    private val tall = YardRect(left = 0, top = 0, right = 2, bottom = 20)

    private fun landscapeViewport() = YardViewport().apply {
        size = IntSize(1000, 400)
        configure(tall, maxZoom = 200f, insets = Rect.Zero)
    }

    @Test
    fun `a bed can be zoomed into until it fills the map`() {
        val viewport = landscapeViewport()

        assertTrue(viewport.canZoomIn(tall))
    }

    @Test
    fun `a bed that already fills the map cannot be zoomed into`() {
        val viewport = landscapeViewport()
        viewport.transformBy(Offset.Zero, Offset.Zero, zoomFactor = 400f / 20f / viewport.zoom)

        assertFalse(viewport.canZoomIn(tall))
    }
}
