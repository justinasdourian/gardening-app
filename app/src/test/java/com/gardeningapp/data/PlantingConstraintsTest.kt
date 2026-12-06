package com.gardeningapp.data

import android.database.sqlite.SQLiteConstraintException
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.PlantingEntity
import java.time.LocalDate
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Checks the rules the database enforces on its own, bypassing the repository. */
@RunWith(RobolectricTestRunner::class)
class PlantingConstraintsTest : DatabaseTestBase() {
    private val april = LocalDate.of(2026, 4, 1)
    private val july = LocalDate.of(2026, 7, 1)

    private suspend fun insertBedAndCrop(): Pair<Long, Long> {
        val bedId = db.bedDao().insert(
            BedEntity(name = "Bed", rowCount = 8, columnCount = 4, yardX = 0, yardY = 0, quarterTurns = 0),
        )
        val cropId = db.cropDao().insert(CropEntity(name = "Tomato", normalizedName = "tomato"))
        return bedId to cropId
    }

    private fun plantingAt2x3(bedId: Long, cropId: Long, removedDate: LocalDate? = null) = PlantingEntity(
        bedId = bedId,
        rowIndex = 2,
        columnIndex = 3,
        cropId = cropId,
        variety = null,
        plantCount = 1,
        plantedDate = april,
        removedDate = removedDate,
    )

    @Test
    fun `a second active planting in the same square is rejected`() = runTest {
        val (bedId, cropId) = insertBedAndCrop()
        db.plantingDao().insert(plantingAt2x3(bedId, cropId))

        val error = assertFailsWith<SQLiteConstraintException> {
            db.plantingDao().insert(plantingAt2x3(bedId, cropId))
        }
        assertContains(error.message.orEmpty(), "UNIQUE", ignoreCase = true)
    }

    @Test
    fun `any number of removed plantings can share a square`() = runTest {
        val (bedId, cropId) = insertBedAndCrop()

        db.plantingDao().insert(plantingAt2x3(bedId, cropId, removedDate = july))
        db.plantingDao().insert(plantingAt2x3(bedId, cropId, removedDate = july))
        db.plantingDao().insert(plantingAt2x3(bedId, cropId))

        assertEquals(3, db.plantingDao().getHistory(bedId, row = 2, column = 3).size)
    }

    @Test
    fun `a duplicate normalized crop name is rejected`() = runTest {
        insertBedAndCrop()

        val error = assertFailsWith<SQLiteConstraintException> {
            db.cropDao().insert(CropEntity(name = "TOMATO", normalizedName = "tomato"))
        }
        assertContains(error.message.orEmpty(), "UNIQUE", ignoreCase = true)
    }

    @Test
    fun `a planting must reference an existing bed and crop`() = runTest {
        val error = assertFailsWith<SQLiteConstraintException> {
            db.plantingDao().insert(plantingAt2x3(bedId = 99, cropId = 99))
        }
        assertContains(error.message.orEmpty(), "FOREIGN KEY", ignoreCase = true)
    }
}
