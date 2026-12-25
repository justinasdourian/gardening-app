package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedPlacement
import kotlin.test.Test
import kotlin.test.assertEquals

class TagWidthsTest {
    /** At the largest font a character is about 14 pixels wide, and the calyx and padding take 27. */
    private val sizes = TagSizes(reach = 40f, chrome = 27f, maxWidth = 120f, neighborGap = 4f)
    private val zoom = 10f

    private fun bed(id: Long, name: String, x: Int, y: Int = 0, columns: Int = 2) =
        Bed(id, name, rowCount = 4, columnCount = columns, placement = BedPlacement(x, y))

    private fun widths(beds: List<Bed>, selectedBedId: Long? = null) =
        tagWidths(beds, zoom, selectedBedId, sizes) { it.name.length * 14f }

    private fun fit(name: String, width: Float) = fitName(name, width - sizes.chrome) { it.length * 14f }

    @Test
    fun `a short name on a 2 ft bed gets a tag that fits all of it`() {
        val width = widths(listOf(bed(1, "Bed B", x = 0))).getValue(1)

        assertEquals(97f, width)
        assertEquals("Bed B", fit("Bed B", width))
    }

    @Test
    fun `a two digit name still fits at the largest font`() {
        val width = widths(listOf(bed(1, "Bed 12", x = 0))).getValue(1)

        assertEquals("Bed 12", fit("Bed 12", width))
    }

    @Test
    fun `a long name stops at the maximum width and ends in three dots`() {
        val width = widths(listOf(bed(1, "Tomato bed by the fence", x = 0))).getValue(1)

        assertEquals(120f, width)
        assertEquals("Tom...", fit("Tomato bed by the fence", width))
    }

    @Test
    fun `a tag is never narrower than its bed`() {
        val wide = bed(1, "Hi", x = 0, columns = 12)

        assertEquals(120f, widths(listOf(wide)).getValue(1))
    }

    @Test
    fun `a neighbor to the right limits the room and leaving a gap`() {
        val beds = listOf(bed(1, "Bed B", x = 0), bed(2, "Bed C", x = 10))

        assertEquals(96f, widths(beds).getValue(1))
        assertEquals(97f, widths(beds).getValue(2))
    }

    @Test
    fun `flush 2 ft beds fall back to their own width and show only the calyx`() {
        val beds = listOf(bed(1, "Bed B", x = 0), bed(2, "Bed C", x = 2))

        val width = widths(beds).getValue(1)

        assertEquals(20f, width)
        assertEquals("", fit("Bed B", width))
    }

    @Test
    fun `a neighbor on another row does not limit the room`() {
        val beds = listOf(bed(1, "Bed B", x = 0), bed(2, "Bed C", x = 2, y = 5))

        assertEquals(97f, widths(beds).getValue(1))
    }

    @Test
    fun `a neighbor to the left does not limit the room`() {
        val beds = listOf(bed(1, "Bed B", x = 5), bed(2, "Bed C", x = 0))

        assertEquals(97f, widths(beds).getValue(1))
    }

    @Test
    fun `the selected bed takes the room it wants and the one beside it fits around`() {
        val beds = listOf(bed(1, "Bed B", x = 0), bed(2, "Bed C", x = 2))

        val widths = widths(beds, selectedBedId = 2)

        assertEquals(20f, widths.getValue(1))
        assertEquals(97f, widths.getValue(2))
        assertEquals(97f, widths(beds, selectedBedId = 1).getValue(1))
    }

    @Test
    fun `with no beds there are no tags`() {
        assertEquals(emptyMap(), widths(emptyList()))
    }
}
