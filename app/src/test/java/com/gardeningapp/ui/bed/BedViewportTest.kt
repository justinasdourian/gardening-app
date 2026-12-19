package com.gardeningapp.ui.bed

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedPoint
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class BedViewportTest {
    private val upright = Bed(1, "Upright", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
    private val turned = upright.copy(placement = BedPlacement(0, 0, quarterTurns = 1))
    private val insets = Rect(10f, 10f, 10f, 10f)

    private fun viewport(bed: Bed = upright) = BedViewport().apply {
        resizeTo(IntSize(420, 820))
        configure(bed, insets)
    }

    @Test
    fun `the bed opens fitted and centered`() {
        val viewport = viewport()

        // 400 by 800 of room for a 4 by 8 foot bed.
        assertEquals(100f, viewport.zoom)
        assertEquals(Offset(10f, 10f), viewport.offset)
    }

    @Test
    fun `pinching zooms about the fingers up to one foot across the screen`() {
        val viewport = viewport()

        viewport.transformBy(Offset(10f, 10f), Offset.Zero, zoomChange = 100f)

        assertEquals(420f, viewport.zoom)
        assertEquals(Offset(10f, 10f), viewport.offset)
    }

    @Test
    fun `pinching out never goes below the fit`() {
        val viewport = viewport()

        viewport.transformBy(Offset(200f, 400f), Offset.Zero, zoomChange = 0.1f)

        assertEquals(viewport.fitZoom, viewport.zoom)
    }

    @Test
    fun `panning a zoomed bed keeps it on screen`() {
        val viewport = viewport()
        viewport.transformBy(Offset(10f, 10f), Offset.Zero, zoomChange = 2f)

        viewport.transformBy(Offset.Zero, Offset(10_000f, 10_000f), zoomChange = 1f)
        assertEquals(Offset(10f, 10f), viewport.offset)

        viewport.transformBy(Offset.Zero, Offset(-10_000f, -10_000f), zoomChange = 1f)
        assertEquals(Offset(420f - 10f - 800f, 820f - 10f - 1600f), viewport.offset)
    }

    @Test
    fun `a point on the bed is found in bed units`() {
        val viewport = viewport()

        assertEquals(BedPoint(48, 144), viewport.bedPointAt(Offset(10f + 50f, 10f + 150f), upright))
        assertNull(viewport.bedPointAt(Offset(5f, 5f), upright))
        assertNull(viewport.bedPointAt(Offset(10f + 401f, 100f), upright))
    }

    @Test
    fun `a point on a turned bed is found in the bed's own units`() {
        val viewport = viewport(turned)
        // The turned bed is 8 feet wide and 4 tall on screen, so it fits at 50 px per foot.
        val point = assertNotNull(viewport.bedPointAt(viewport.offset, turned))

        // A quarter turn clockwise puts the bed's top left corner at the top right of the view.
        assertTrue(point.x in 0 until 96 * 4 && point.y in 0 until 96 * 8)
        assertEquals(0, point.x)
        assertEquals(96 * 8 - 1, point.y)
    }

    @Test
    fun `the planting shows above what covers the bottom`() {
        val viewport = viewport()
        viewport.transformBy(Offset(10f, 10f), Offset.Zero, zoomChange = 3f)
        val low = BedArea.foot(7, 0)

        val target = viewport.revealTarget(low, bottomInset = 300f)

        assertTrue(target.y + low.bottom * viewport.perUnit <= 820f - 10f - 300f + 0.5f)
    }

    @Test
    fun `saved state brings the bed back where it was`() {
        val viewport = viewport()
        viewport.transformBy(Offset(10f, 10f), Offset(-30f, -40f), zoomChange = 2f)

        val saved = with(BedViewport.Saver) { SaverScope { true }.save(viewport) }
        val restored = BedViewport.Saver.restore(requireNotNull(saved))

        assertEquals(viewport.zoom, requireNotNull(restored).zoom)
        assertEquals(viewport.offset, restored.offset)
    }
}
