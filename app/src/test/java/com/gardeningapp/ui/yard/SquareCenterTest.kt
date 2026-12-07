package com.gardeningapp.ui.yard

import com.gardeningapp.data.BedSquare
import kotlin.test.assertEquals
import org.junit.Test

class SquareCenterTest {
    private val bed = YardPreviewData.beds.first()

    @Test
    fun `a corner square sits inside the wood frame`() {
        val frame = framePadding(zoom = 100f, minPadding = 2f)
        val footprint = bed.footprint

        val center = squareCenter(bed, BedSquare(0, 0), zoom = 100f, minPadding = 2f)

        val cellWidth = (footprint.width * 100f - 2 * frame) / footprint.width
        val cellHeight = (footprint.height * 100f - 2 * frame) / footprint.height
        assertEquals(footprint.left * 100f + frame + cellWidth / 2, center.x, 0.01f)
        assertEquals(footprint.top * 100f + frame + cellHeight / 2, center.y, 0.01f)
    }
}
