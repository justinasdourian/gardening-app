package com.gardeningapp.ui.bed

import com.gardeningapp.data.Planting
import com.gardeningapp.ui.yard.YardPreviewData
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class PlantingChangesTest {
    private val today = YardPreviewData.today
    private val planting = YardPreviewData.state.plantings.getValue(1).first()

    private fun bed(vararg plantings: Planting) = plantings.toList()

    @Test
    fun `a crop that appears was planted`() {
        val changes = changesBetween(bed(), bed(planting), today)

        assertEquals(planting, changes.planted)
        assertNull(changes.cleared)
    }

    @Test
    fun `a crop that disappears was cleared`() {
        val changes = changesBetween(bed(planting), bed(), today)

        assertEquals(planting, changes.cleared)
        assertNull(changes.planted)
    }

    @Test
    fun `editing a crop moves nothing`() {
        val edited = planting.copy(cropName = "Okra", notes = "Moved the label")

        assertEquals(PlantingChanges(), changesBetween(bed(planting), bed(edited), today))
    }

    @Test
    fun `resizing a planting moves nothing`() {
        val resized = planting.copy(area = planting.area.copy(width = 192))

        assertEquals(PlantingChanges(), changesBetween(bed(planting), bed(resized), today))
    }

    @Test
    fun `planning a crop or canceling the plan animates nothing`() {
        val planned = planting.copy(plantedDate = today.plusDays(3))

        assertEquals(PlantingChanges(), changesBetween(bed(), bed(planned), today))
        assertEquals(PlantingChanges(), changesBetween(bed(planned), bed(), today))
    }
}
