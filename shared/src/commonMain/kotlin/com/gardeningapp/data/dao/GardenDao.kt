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

    /** Deletes the harvests, reminders, plantings and beds of a garden, leaving its own row. */
    @Query(
        """
        DELETE FROM harvests WHERE plantingId IN
            (SELECT plantings.id FROM plantings JOIN beds ON beds.id = plantings.bedId WHERE beds.gardenId = :id)
        """,
    )
    suspend fun deleteHarvestsIn(id: Long)

    @Query(
        """
        DELETE FROM reminders WHERE plantingId IN
            (SELECT plantings.id FROM plantings JOIN beds ON beds.id = plantings.bedId WHERE beds.gardenId = :id)
        """,
    )
    suspend fun deleteRemindersIn(id: Long)

    @Query("DELETE FROM plantings WHERE bedId IN (SELECT id FROM beds WHERE gardenId = :id)")
    suspend fun deletePlantingsIn(id: Long)

    @Query("DELETE FROM beds WHERE gardenId = :id")
    suspend fun deleteBedsIn(id: Long)

    @Query("SELECT * FROM gardens WHERE id = :id")
    suspend fun getById(id: Long): GardenEntity?

    /** The gardens she has, oldest first. Removed ones are left out. */
    @Query("SELECT * FROM gardens WHERE removedDate IS NULL ORDER BY id")
    suspend fun getActive(): List<GardenEntity>

    @Query("SELECT * FROM gardens WHERE removedDate IS NULL ORDER BY id")
    fun observeActive(): Flow<List<GardenEntity>>
}
