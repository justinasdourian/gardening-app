package com.gardeningapp.data

import android.database.sqlite.SQLiteConstraintException
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.GardenEntity
import com.gardeningapp.data.entity.PlantingEntity
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Checks the rules the database enforces on its own, bypassing the repository. */
@RunWith(RobolectricTestRunner::class)
class PlantingConstraintsTest : DatabaseTestBase() {
    private val april = LocalDate(2026, 4, 1)

    private suspend fun insertBedAndCrop(): Pair<Long, Long> {
        val gardenId = db.gardenDao().insert(
            GardenEntity(name = "My garden", zipCode = null, zone = null, createdDate = april),
        )
        val bedId = db.bedDao().insert(
            BedEntity(
                name = "Bed",
                rowCount = 8,
                columnCount = 4,
                yardX = 0,
                yardY = 0,
                quarterTurns = 0,
                gardenId = gardenId,
            ),
        )
        val cropId = db.cropDao().insert(CropEntity(name = "Tomato", normalizedName = "tomato"))
        return bedId to cropId
    }

    private fun planting(bedId: Long, cropId: Long) = PlantingEntity(
        bedId = bedId,
        areaLeft = 288,
        areaTop = 192,
        areaWidth = 96,
        areaHeight = 96,
        cropId = cropId,
        variety = null,
        sowing = Sowing.Planted,
        plantCount = 1,
        plantedDate = april,
        removedDate = null,
    )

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
            db.plantingDao().insert(planting(bedId = 99, cropId = 99))
        }
        assertContains(error.message.orEmpty(), "FOREIGN KEY", ignoreCase = true)
    }
}
