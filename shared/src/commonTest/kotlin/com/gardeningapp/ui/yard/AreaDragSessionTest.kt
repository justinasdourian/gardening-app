package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AreaDragSessionTest {
    private val bed = Bed(1, "Bed", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))

    /** 100 pixels a foot, the bed's corner at (10, 10). */
    private val viewport = YardViewport().apply {
        resizeTo(IntSize(420, 820))
        showEmptyYard(100f)
        transformBy(Offset.Zero, Offset(10f, 10f) - offset, 1f)
    }

    private var target: ResizeTarget? = target()
    private val resized = mutableListOf<BedArea>()

    private val session = AreaDragSession(
        viewport = viewport,
        sizes = ResizeSizes(handlePx = 48f, magnetPx = 18f),
        target = { target },
        onResized = { _, area -> resized += area },
    )

    private fun target(area: BedArea = BedArea.foot(1, 1), others: List<BedArea> = emptyList()) =
        ResizeTarget(plantingId = 1, bed = bed, area = area, others = others)

    /** The pixel a little inside the spot [x] by [y] feet into the bed. */
    private fun at(x: Double, y: Double) = Offset(10.5f + (x * 100).toFloat(), 10.5f + (y * 100).toFloat())

    @Test
    fun `dragging a handle resizes that side and reports it on lift`() {
        // The middle of its right side.
        session.start(at(2.0, 1.5))
        session.update(at(3.0, 1.5))
        session.finish()

        assertEquals(listOf(BedArea(96, 96, 192, 96)), resized)
        assertNull(session.drag)
    }

    @Test
    fun `a handle keeps the gap between finger and edge while dragging`() {
        // 12 pixels outside the right side, still on its handle.
        session.start(at(2.13, 1.5))
        session.update(at(2.63, 1.5))

        assertEquals(BedArea(96, 96, 144, 96), session.drag?.area)
    }

    @Test
    fun `a handle drag stops at the minimum size`() {
        session.start(at(2.0, 1.5))
        session.update(at(0.5, 1.5))

        assertEquals(BedArea(96, 96, BedArea.MIN_SIDE, 96), session.drag?.area)
    }

    @Test
    fun `a handle drag stops at a neighbor`() {
        target = target(others = listOf(BedArea.foot(1, 2)))

        session.start(at(2.0, 1.5))
        session.update(at(3.5, 1.5))

        assertEquals(BedArea.foot(1, 1), session.drag?.area)
    }

    @Test
    fun `the middle of a planting is not a handle`() {
        assertFalse(session.isOnHandle(at(1.5, 1.5)))
        session.start(at(1.5, 1.5))
        assertNull(session.drag)
    }

    @Test
    fun `with nothing selected there are no handles`() {
        target = null

        assertFalse(session.isOnHandle(at(2.0, 1.5)))
    }

    @Test
    fun `a drag that ends where it began reports nothing`() {
        session.start(at(2.0, 1.5))
        session.update(at(2.0, 1.5))
        session.finish()

        assertEquals(emptyList(), resized)
    }

    @Test
    fun `a second finger drops the drag and nothing is reported`() {
        session.start(at(2.0, 1.5))
        session.update(at(3.0, 1.5))

        session.cancel()
        session.finish()

        assertNull(session.drag)
        assertEquals(emptyList(), resized)
    }
}
