package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate

class PlantingEntityTest {
    private val july = LocalDate(2026, 7, 1)
    private val active = PlantingEntity(
        bedId = 1,
        areaLeft = 0,
        areaTop = 0,
        areaWidth = 96,
        areaHeight = 96,
        cropId = 1,
        variety = null,
        sowing = Sowing.Planted,
        plantCount = 1,
        plantedDate = LocalDate(2026, 4, 1),
        removedDate = null,
    )

    @Test
    fun `a sown planting has no count and a planted one has at least one`() {
        val sown = active.copy(sowing = Sowing.Sown, plantCount = null)

        assertNull(sown.plantCount)
        assertEquals(BedArea(0, 0, 96, 96), sown.area)
        assertFailsWith<IllegalArgumentException> { active.copy(sowing = Sowing.Sown) }
        assertFailsWith<IllegalArgumentException> { active.copy(plantCount = null) }
        assertFailsWith<IllegalArgumentException> { active.copy(plantCount = 0) }
    }

    @Test
    fun `canceled and bed name are rejected on an active planting`() {
        assertFailsWith<IllegalArgumentException> { active.copy(isCanceled = true) }
        assertFailsWith<IllegalArgumentException> { active.copy(clearedBedName = "Bed 1") }
    }

    @Test
    fun `a cleared planting can be canceled and carry a bed name`() {
        val canceled = active.copy(removedDate = july, isCanceled = true, clearedBedName = "Bed 1")

        assertEquals(true, canceled.isCanceled)
        assertEquals("Bed 1", canceled.clearedBedName)
    }
}
