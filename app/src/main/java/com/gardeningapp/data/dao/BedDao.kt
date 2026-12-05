package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.gardeningapp.data.entity.BedEntity

@Dao
interface BedDao {
    @Insert
    suspend fun insert(bed: BedEntity): Long

    @Query("SELECT * FROM beds WHERE id = :id")
    suspend fun getById(id: Long): BedEntity?

    @Query("SELECT * FROM beds ORDER BY id LIMIT 1")
    suspend fun getFirst(): BedEntity?
}
