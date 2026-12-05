package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class PlantingEntityTest {
    private val active = PlantingEntity(
        bedId = 1, rowIndex = 0, columnIndex = 0, cropId = 1, variety = null,
        plantCount = 1, plantedDate = LocalDate.of(2026, 4, 1), removedDate = null,
    )

    @Test
    fun activeMarkerFollowsRemovedDate() {
        assertEquals(true, active.activeMarker)
        val removed = active.withRemovedDate(LocalDate.of(2026, 7, 1))
        assertNull(removed.activeMarker)
        assertEquals(true, removed.withRemovedDate(null).activeMarker)
    }

    @Test
    fun inconsistentActiveMarkerIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            active.copy(removedDate = LocalDate.of(2026, 7, 1))
        }
    }
}
