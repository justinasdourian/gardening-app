package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PlantingEntityTest {
    private val july = LocalDate.of(2026, 7, 1)
    private val active = PlantingEntity(
        bedId = 1,
        rowIndex = 0,
        columnIndex = 0,
        cropId = 1,
        variety = null,
        plantCount = 1,
        plantedDate = LocalDate.of(2026, 4, 1),
        removedDate = null,
    )

    @Test
    fun `active marker follows the removed date`() {
        val removed = active.withRemovedDate(july)

        assertEquals(true, active.activeMarker)
        assertNull(removed.activeMarker)
        assertEquals(true, removed.withRemovedDate(null).activeMarker)
    }

    @Test
    fun `an inconsistent active marker is rejected`() {
        assertFailsWith<IllegalArgumentException> { active.copy(removedDate = july) }
    }
}
