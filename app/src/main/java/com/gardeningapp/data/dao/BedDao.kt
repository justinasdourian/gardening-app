package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gardeningapp.data.entity.BedEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BedDao {
    @Insert
    suspend fun insert(bed: BedEntity): Long

    @Update
    suspend fun update(bed: BedEntity)

    @Delete
    suspend fun delete(bed: BedEntity)

    @Query("SELECT * FROM beds WHERE id = :id")
    suspend fun getById(id: Long): BedEntity?

    @Query("SELECT * FROM beds WHERE archivedDate IS NULL ORDER BY id LIMIT 1")
    suspend fun getFirstActive(): BedEntity?

    @Query("SELECT * FROM beds WHERE archivedDate IS NULL ORDER BY id")
    suspend fun getActive(): List<BedEntity>

    @Query("SELECT * FROM beds WHERE archivedDate IS NULL ORDER BY id")
    fun observeActive(): Flow<List<BedEntity>>
}
