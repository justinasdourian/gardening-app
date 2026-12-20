package com.gardeningapp.ui.bed

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class AreaDragSessionTest {
    private val bed = Bed(1, "Bed", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))

    /** 100 pixels a foot, the bed's corner at (10, 10). */
    private val viewport = BedViewport().apply {
        resizeTo(IntSize(420, 820))
        configure(bed, Rect(10f, 10f, 10f, 10f))
    }

    private var plantings = emptyList<Planting>()
    private var selectedId: Long? = null
    private val drawn = mutableListOf<BedArea>()
    private val changes = mutableListOf<Triple<Long, BedArea, Boolean>>()

    private val session = AreaDragSession(
        viewport = viewport,
        context = { DragContext(bed, plantings, selectedId, targetPx = 48f) },
        onDrawn = { drawn += it },
        onChange = { id, area, isResize -> changes += Triple(id, area, isResize) },
    )

    /** The pixel a little inside the spot [x] by [y] feet into the bed. */
    private fun at(x: Double, y: Double) = Offset(10.5f + (x * 100).toFloat(), 10.5f + (y * 100).toFloat())

    private fun planting(id: Long, area: BedArea) = Planting(
        id = id,
        bedId = 1,
        area = area,
        cropId = 1,
        cropName = "Kale",
        variety = null,
        sowing = Sowing.Planted,
        plantCount = 1,
        plantedDate = LocalDate.of(2026, 12, 1),
        removedDate = null,
        notes = null,
        isCanceled = false,
        seedPacketId = null,
    )

    @Test
    fun `dragging across open ground draws that rectangle and reports it on lift`() {
        assertTrue(session.start(at(1.0, 1.0)))

        session.update(at(3.0, 2.5))
        assertEquals(BedArea(96, 96, 192, 144), session.drag?.area)
        session.finish()

        assertEquals(listOf(BedArea(96, 96, 192, 144)), drawn)
        assertNull(session.drag)
    }

    @Test
    fun `a drawn rectangle under the minimum reports nothing`() {
        session.start(at(1.0, 1.0))

        session.update(at(1.05, 1.05))
        session.finish()

        assertEquals(emptyList(), drawn)
    }

    @Test
    fun `a drag from an unselected planting does nothing`() {
        plantings = listOf(planting(1, BedArea.foot(1, 1)))

        assertFalse(session.start(at(1.5, 1.5)))

        assertNull(session.drag)
    }

    @Test
    fun `a drag from open ground by a small unselected planting does nothing`() {
        plantings = listOf(planting(1, BedArea(96, 96, 24, 24)))

        // A few pixels off a planting too small to touch, within its 48 dp target.
        assertFalse(session.start(at(1.28, 1.1)))
    }

    @Test
    fun `dragging the selected planting moves it and reports the move on lift`() {
        plantings = listOf(planting(1, BedArea.foot(1, 1)))
        selectedId = 1

        assertTrue(session.start(at(1.5, 1.5)))
        session.update(at(2.5, 2.5))
        session.finish()

        assertEquals(listOf(Triple(1L, BedArea.foot(2, 2), false)), changes)
    }

    @Test
    fun `a move stops at a neighbor and the bed edge`() {
        plantings = listOf(planting(1, BedArea.foot(1, 1)), planting(2, BedArea.foot(1, 2)))
        selectedId = 1

        session.start(at(1.5, 1.5))
        session.update(at(3.5, 1.5))

        assertEquals(BedArea.foot(1, 1), session.drag?.area)
    }

    @Test
    fun `a move that ends where it began reports nothing`() {
        plantings = listOf(planting(1, BedArea.foot(1, 1)))
        selectedId = 1

        session.start(at(1.5, 1.5))
        session.update(at(1.5, 1.5))
        session.finish()

        assertEquals(emptyList(), changes)
    }

    @Test
    fun `dragging a handle of the selected planting resizes that side`() {
        plantings = listOf(planting(1, BedArea.foot(1, 1)))
        selectedId = 1

        // The middle of its right side.
        assertTrue(session.start(at(2.0, 1.5)))
        session.update(at(3.0, 1.5))
        session.finish()

        assertEquals(listOf(Triple(1L, BedArea(96, 96, 192, 96), true)), changes)
    }

    @Test
    fun `a handle keeps the gap between finger and edge while dragging`() {
        plantings = listOf(planting(1, BedArea.foot(1, 1)))
        selectedId = 1

        // 12 pixels outside the right side, still on its handle.
        assertTrue(session.start(at(2.13, 1.5)))
        session.update(at(2.63, 1.5))

        assertEquals(BedArea(96, 96, 144, 96), session.drag?.area)
    }

    @Test
    fun `a handle drag stops at the minimum size`() {
        plantings = listOf(planting(1, BedArea.foot(1, 1)))
        selectedId = 1

        session.start(at(2.0, 1.5))
        session.update(at(0.5, 1.5))

        assertEquals(BedArea(96, 96, BedArea.MIN_SIDE, 96), session.drag?.area)
    }

    @Test
    fun `a second finger drops the drag and nothing is reported`() {
        session.start(at(1.0, 1.0))
        session.update(at(2.0, 2.0))

        session.cancel()
        session.finish()

        assertNull(session.drag)
        assertEquals(emptyList(), drawn)
    }

    @Test
    fun `a drag from off the bed does nothing`() {
        assertFalse(session.start(Offset(2f, 2f)))
    }
}
