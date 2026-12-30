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

    /** The beds on a garden's map. */
    @Query("SELECT * FROM beds WHERE gardenId = :gardenId AND archivedDate IS NULL ORDER BY id")
    suspend fun getActive(gardenId: Long): List<BedEntity>

    /** Every bed of a garden, archived ones too. */
    @Query("SELECT * FROM beds WHERE gardenId = :gardenId ORDER BY id")
    suspend fun getAllIn(gardenId: Long): List<BedEntity>

    @Query("SELECT * FROM beds WHERE archivedDate IS NULL ORDER BY id")
    fun observeActive(): Flow<List<BedEntity>>
}
