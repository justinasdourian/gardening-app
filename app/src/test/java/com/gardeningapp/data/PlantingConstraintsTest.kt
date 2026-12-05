package com.gardeningapp.data

import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.PlantingEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** Checks the invariants the database itself enforces, bypassing the repository. */
@RunWith(RobolectricTestRunner::class)
class PlantingConstraintsTest : DatabaseTestBase() {
    private val april = LocalDate.of(2026, 4, 1)

    private suspend fun seed(): Pair<Long, Long> {
        val bedId = db.bedDao().insert(BedEntity(name = "Bed", widthSquares = 4, lengthSquares = 8))
        val cropId = db.cropDao().insert(CropEntity(name = "Tomato", normalizedName = "tomato"))
        return bedId to cropId
    }

    private fun planting(bedId: Long, cropId: Long, removed: LocalDate? = null) = PlantingEntity(
        bedId = bedId, rowIndex = 2, columnIndex = 3, cropId = cropId, variety = null,
        plantCount = 1, plantedDate = april, removedDate = removed,
    )

    @Test
    fun secondActivePlantingInSameSquareIsRejected() = runTest {
        val (bedId, cropId) = seed()
        db.plantingDao().insert(planting(bedId, cropId))
        try {
            db.plantingDao().insert(planting(bedId, cropId))
            fail("Expected unique constraint violation")
        } catch (e: Exception) {
            assertTrue(e.message.orEmpty(), e.message.orEmpty().contains("UNIQUE", ignoreCase = true))
        }
    }

    @Test
    fun manyRemovedPlantingsInSameSquareAreAllowed() = runTest {
        val (bedId, cropId) = seed()
        val july = LocalDate.of(2026, 7, 1)
        db.plantingDao().insert(planting(bedId, cropId, removed = july))
        db.plantingDao().insert(planting(bedId, cropId, removed = july))
        db.plantingDao().insert(planting(bedId, cropId))
        assertEquals(3, db.plantingDao().getHistory(bedId, 2, 3).size)
    }

    @Test
    fun duplicateNormalizedCropNameIsRejected() = runTest {
        seed()
        try {
            db.cropDao().insert(CropEntity(name = "TOMATO", normalizedName = "tomato"))
            fail("Expected unique constraint violation")
        } catch (e: Exception) {
            assertTrue(e.message.orEmpty(), e.message.orEmpty().contains("UNIQUE", ignoreCase = true))
        }
    }

    @Test
    fun plantingMustReferenceExistingBedAndCrop() = runTest {
        try {
            db.plantingDao().insert(planting(bedId = 99, cropId = 99))
            fail("Expected foreign key violation")
        } catch (e: Exception) {
            assertTrue(e.message.orEmpty(), e.message.orEmpty().contains("FOREIGN KEY", ignoreCase = true))
        }
    }
}
