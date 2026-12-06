package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.YardRect
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class YardViewportTest {
    private val tall = YardRect(left = 0, top = 0, right = 2, bottom = 20)

    private fun landscapeViewport() = YardViewport().apply {
        resizeTo(IntSize(1000, 400))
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

    @Test
    fun `rotating a view that shows every bed asks for a new fit`() {
        val viewport = landscapeViewport()
        viewport.jumpToFitAll(tall)
        viewport.hasFitted = true

        viewport.resizeTo(IntSize(400, 1000))

        assertFalse(viewport.hasFitted)
    }

    @Test
    fun `rotating a zoomed in view keeps the same yard point at the middle`() {
        val viewport = landscapeViewport()
        viewport.transformBy(Offset.Zero, Offset.Zero, zoomFactor = 3f)
        val middle = viewport.toYard(Offset(500f, 200f))

        viewport.resizeTo(IntSize(400, 1000))

        assertEquals(middle.x, viewport.toYard(Offset(200f, 500f)).x, absoluteTolerance = 0.01f)
        assertEquals(middle.y, viewport.toYard(Offset(200f, 500f)).y, absoluteTolerance = 0.01f)
    }
}
