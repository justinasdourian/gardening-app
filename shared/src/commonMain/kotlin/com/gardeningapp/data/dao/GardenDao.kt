package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gardeningapp.data.entity.GardenEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GardenDao {
    @Insert
    suspend fun insert(garden: GardenEntity): Long

    @Update
    suspend fun update(garden: GardenEntity)

    @Delete
    suspend fun delete(garden: GardenEntity)

    @Query("SELECT * FROM gardens WHERE id = :id")
    suspend fun getById(id: Long): GardenEntity?

    /** The gardens she has, oldest first. Removed ones are left out. */
    @Query("SELECT * FROM gardens WHERE removedDate IS NULL ORDER BY id")
    suspend fun getActive(): List<GardenEntity>

    @Query("SELECT * FROM gardens WHERE removedDate IS NULL ORDER BY id")
    fun observeActive(): Flow<List<GardenEntity>>
}
