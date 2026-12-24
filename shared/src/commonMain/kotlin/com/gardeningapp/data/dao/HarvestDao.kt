package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.gardeningapp.data.CelebratedCrop
import com.gardeningapp.data.entity.HarvestEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
interface HarvestDao {
    @Insert
    suspend fun insert(harvest: HarvestEntity): Long

    @Update
    suspend fun update(harvest: HarvestEntity)

    /** Puts a row back as it was, under the same id. */
    @Upsert
    suspend fun upsert(harvest: HarvestEntity)

    @Query("DELETE FROM harvests WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM harvests WHERE id = :id")
    suspend fun getById(id: Long): HarvestEntity?

    @Query("SELECT * FROM harvests WHERE plantingId = :plantingId ORDER BY date, id")
    suspend fun getForPlanting(plantingId: Long): List<HarvestEntity>

    @Query("SELECT * FROM harvests WHERE plantingId = :plantingId ORDER BY date, id")
    fun observeForPlanting(plantingId: Long): Flow<List<HarvestEntity>>

    /** The harvests of every planting still in the ground, oldest first. */
    @Query(
        """
        SELECT harvests.* FROM harvests
        JOIN plantings ON plantings.id = harvests.plantingId
        WHERE plantings.removedDate IS NULL
        ORDER BY harvests.date, harvests.id
        """,
    )
    fun observeActive(): Flow<List<HarvestEntity>>

    @Query("SELECT COUNT(*) FROM harvests")
    suspend fun count(): Int

    /** The crop and variety of the last [limit] harvests logged, newest first. */
    @Query(
        """
        SELECT crops.name AS cropName, plantings.variety AS variety FROM harvests
        JOIN plantings ON plantings.id = harvests.plantingId
        JOIN crops ON crops.id = plantings.cropId
        ORDER BY harvests.id DESC LIMIT :limit
        """,
    )
    suspend fun latestCrops(limit: Int): List<CelebratedCrop>

    @Query("SELECT MIN(date) FROM harvests WHERE plantingId = :plantingId")
    suspend fun firstDate(plantingId: Long): LocalDate?

    @Query("SELECT MAX(date) FROM harvests WHERE plantingId = :plantingId")
    suspend fun lastDate(plantingId: Long): LocalDate?
}
