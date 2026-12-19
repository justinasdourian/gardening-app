package com.gardeningapp.ui.yard

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class SquareChangesTest {
    private val today = YardPreviewData.today
    private val bed = YardPreviewData.beds.first()
    private val square = BedArea.foot(0, 0)
    private val planting = YardPreviewData.state.plantings.getValue(bed.id).values.first()

    private fun yard(planting: Planting? = null) = YardSnapshot(
        beds = listOf(bed),
        plantings = planting?.let { mapOf(bed.id to mapOf(square to it)) }.orEmpty(),
    )

    @Test
    fun `a crop that appears was planted`() {
        val changes = changesBetween(yard(), yard(planting), today)

        assertEquals(SquareChange(bed, square, planting), changes.planted)
        assertNull(changes.cleared)
    }

    @Test
    fun `a crop that disappears was cleared`() {
        val changes = changesBetween(yard(planting), yard(), today)

        assertEquals(SquareChange(bed, square, planting), changes.cleared)
        assertNull(changes.planted)
    }

    @Test
    fun `editing a crop moves nothing`() {
        val edited = planting.copy(cropName = "Okra", notes = "Moved the label")

        assertEquals(SquareChanges(), changesBetween(yard(planting), yard(edited), today))
    }

    @Test
    fun `the first load animates nothing`() {
        val notLoaded = YardSnapshot(emptyList(), emptyMap())

        assertEquals(SquareChanges(), changesBetween(notLoaded, yard(planting), today))
    }

    @Test
    fun `planning a crop or canceling the plan animates nothing`() {
        val planned = planting.copy(plantedDate = today.plusDays(3))

        assertEquals(SquareChanges(), changesBetween(yard(), yard(planned), today))
        assertEquals(SquareChanges(), changesBetween(yard(planned), yard(), today))
    }
}
