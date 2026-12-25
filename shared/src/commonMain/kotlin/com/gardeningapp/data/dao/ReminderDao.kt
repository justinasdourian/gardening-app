package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.entity.UsualReminderEntity
import kotlinx.coroutines.flow.Flow

/** Reminders, her usual timing and her own list. */
@Dao
interface ReminderDao {
    @Insert
    suspend fun insert(reminder: ReminderEntity): Long

    /** Updates a row, or puts back one that was deleted, for Undo. */
    @Upsert
    suspend fun upsert(reminder: ReminderEntity)

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE plantingId = :plantingId ORDER BY id")
    suspend fun getForPlanting(plantingId: Long): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE type = :type ORDER BY id")
    suspend fun getOfType(type: ReminderType): List<ReminderEntity>

    /** The reminders of plantings still in their beds, planned ones included. */
    @Query(
        """
        SELECT reminders.* FROM reminders
        JOIN plantings ON plantings.id = reminders.plantingId
        WHERE plantings.removedDate IS NULL
        ORDER BY reminders.id
        """,
    )
    fun observeActive(): Flow<List<ReminderEntity>>

    @Query(
        """
        SELECT reminders.* FROM reminders
        JOIN plantings ON plantings.id = reminders.plantingId
        WHERE plantings.removedDate IS NULL
        ORDER BY reminders.id
        """,
    )
    suspend fun getActive(): List<ReminderEntity>

    @Query("SELECT * FROM usual_reminders")
    fun observeUsual(): Flow<List<UsualReminderEntity>>

    @Query("SELECT * FROM usual_reminders WHERE type = :type")
    suspend fun getUsual(type: ReminderType): UsualReminderEntity?

    @Query("SELECT * FROM usual_reminders")
    suspend fun getAllUsual(): List<UsualReminderEntity>

    @Upsert
    suspend fun upsertUsual(usual: UsualReminderEntity)

    @Query("DELETE FROM usual_reminders WHERE type = :type")
    suspend fun deleteUsual(type: ReminderType)

    @Query("DELETE FROM usual_reminders")
    suspend fun deleteAllUsual()

    @Query("SELECT * FROM saved_reminders ORDER BY id")
    fun observeSaved(): Flow<List<SavedReminderEntity>>

    @Query("SELECT * FROM saved_reminders WHERE id = :id")
    suspend fun getSaved(id: Long): SavedReminderEntity?

    @Insert
    suspend fun insertSaved(saved: SavedReminderEntity): Long

    @Update
    suspend fun updateSaved(saved: SavedReminderEntity)

    /** Updates an entry, or puts back one that was deleted, for Undo. */
    @Upsert
    suspend fun upsertSaved(saved: SavedReminderEntity)

    @Query("SELECT * FROM reminders WHERE savedReminderId = :savedId")
    suspend fun getFromSaved(savedId: Long): List<ReminderEntity>

    @Query("DELETE FROM saved_reminders WHERE id = :id")
    suspend fun deleteSaved(id: Long)

    @Query("UPDATE reminders SET title = :title WHERE savedReminderId = :savedId")
    suspend fun renameFromSaved(savedId: Long, title: String)
}
