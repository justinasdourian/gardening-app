package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.gardeningapp.data.entity.HarvestEntity
import java.time.LocalDate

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

    @Query("SELECT MIN(date) FROM harvests WHERE plantingId = :plantingId")
    suspend fun firstDate(plantingId: Long): LocalDate?

    @Query("SELECT MAX(date) FROM harvests WHERE plantingId = :plantingId")
    suspend fun lastDate(plantingId: Long): LocalDate?
}
