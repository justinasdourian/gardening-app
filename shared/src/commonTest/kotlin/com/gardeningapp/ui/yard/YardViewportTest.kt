package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.YardRect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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

    private fun portraitViewport(bounds: YardRect) = YardViewport().apply {
        resizeTo(IntSize(400, 1000))
        configure(bounds, maxZoom = 200f, insets = Rect.Zero)
    }

    @Test
    fun `a lone bed can be zoomed out until the narrow side shows 40 feet of yard`() {
        val viewport = portraitViewport(tall)

        viewport.transformBy(Offset.Zero, Offset.Zero, zoomFactor = 0.001f)

        assertEquals(400f / 40f, viewport.zoom, absoluteTolerance = 0.01f)
    }

    @Test
    fun `a yard wider than 40 feet still zooms out only until every bed fits`() {
        val wide = YardRect(left = 0, top = 0, right = 60, bottom = 4)
        val viewport = portraitViewport(wide)

        viewport.transformBy(Offset.Zero, Offset.Zero, zoomFactor = 0.001f)

        assertEquals(400f / 62f, viewport.zoom, absoluteTolerance = 0.01f)
    }

    @Test
    fun `fit all still frames the beds closer than the zoom out limit`() {
        val viewport = portraitViewport(tall)

        viewport.jumpToFitAll(tall)

        assertEquals(1000f / 22f, viewport.zoom, absoluteTolerance = 0.01f)
    }

    @Test
    fun `rotating a lone bed zoomed out to the limit keeps the same yard point at the middle`() {
        val viewport = portraitViewport(tall)
        viewport.transformBy(Offset.Zero, Offset.Zero, zoomFactor = 0.001f)
        val middle = viewport.toYard(Offset(200f, 500f))

        viewport.resizeTo(IntSize(1000, 400))

        assertEquals(middle.x, viewport.toYard(Offset(500f, 200f)).x, absoluteTolerance = 0.01f)
    }

    @Test
    fun `turning a view that was panned without zooming leaves it unframed`() {
        val viewport = landscapeViewport()
        viewport.jumpToFitAll(tall)
        viewport.hasFitted = true
        viewport.transformBy(Offset.Zero, Offset(80f, 0f), zoomFactor = 1f)

        viewport.resizeTo(IntSize(400, 1000))

        assertTrue(viewport.hasFitted)
    }
}
