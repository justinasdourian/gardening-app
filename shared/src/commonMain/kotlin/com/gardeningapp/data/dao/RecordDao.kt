package com.gardeningapp.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.GardenEntity
import com.gardeningapp.data.entity.HarvestEntity
import com.gardeningapp.data.entity.KeptLinkEntity
import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.entity.SeedPacketEntity
import com.gardeningapp.data.entity.UsualReminderEntity

/** Every row of every table that is saved online, for copying the whole garden out or in. */
@Dao
interface RecordDao {
    @Query("SELECT * FROM gardens ORDER BY id")
    suspend fun gardens(): List<GardenEntity>

    @Query("SELECT * FROM beds ORDER BY id")
    suspend fun beds(): List<BedEntity>

    @Query("SELECT * FROM crops ORDER BY id")
    suspend fun crops(): List<CropEntity>

    @Query("SELECT * FROM seed_packets ORDER BY id")
    suspend fun packets(): List<SeedPacketEntity>

    @Query("SELECT * FROM saved_reminders ORDER BY id")
    suspend fun savedReminders(): List<SavedReminderEntity>

    @Query("SELECT * FROM plantings ORDER BY id")
    suspend fun plantings(): List<PlantingEntity>

    @Query("SELECT * FROM reminders ORDER BY id")
    suspend fun reminders(): List<ReminderEntity>

    @Query("SELECT * FROM harvests ORDER BY id")
    suspend fun harvests(): List<HarvestEntity>

    @Query("SELECT * FROM usual_reminders")
    suspend fun usual(): List<UsualReminderEntity>

    @Query("SELECT * FROM kept_links")
    suspend fun keptLinks(): List<KeptLinkEntity>

    @Insert
    suspend fun insert(garden: GardenEntity): Long

    @Insert
    suspend fun insert(bed: BedEntity): Long

    @Insert
    suspend fun insert(crop: CropEntity): Long

    @Insert
    suspend fun insert(packet: SeedPacketEntity): Long

    @Insert
    suspend fun insert(saved: SavedReminderEntity): Long

    @Insert
    suspend fun insert(planting: PlantingEntity): Long

    @Insert
    suspend fun insert(reminder: ReminderEntity): Long

    @Insert
    suspend fun insert(harvest: HarvestEntity): Long

    @Insert
    suspend fun insert(usual: UsualReminderEntity)

    @Insert
    suspend fun insert(link: KeptLinkEntity)

    @Update
    suspend fun update(garden: GardenEntity)

    @Update
    suspend fun update(bed: BedEntity)

    @Update
    suspend fun update(crop: CropEntity)

    @Update
    suspend fun update(packet: SeedPacketEntity)

    @Update
    suspend fun update(saved: SavedReminderEntity)

    @Update
    suspend fun update(planting: PlantingEntity)

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Update
    suspend fun update(harvest: HarvestEntity)

    @Delete
    suspend fun delete(garden: GardenEntity)

    @Delete
    suspend fun delete(bed: BedEntity)

    @Delete
    suspend fun delete(crop: CropEntity)

    @Delete
    suspend fun delete(packet: SeedPacketEntity)

    @Delete
    suspend fun delete(saved: SavedReminderEntity)

    @Delete
    suspend fun delete(planting: PlantingEntity)

    @Delete
    suspend fun delete(reminder: ReminderEntity)

    @Delete
    suspend fun delete(harvest: HarvestEntity)

    @Query("DELETE FROM usual_reminders")
    suspend fun deleteUsual()

    @Query("DELETE FROM kept_links")
    suspend fun deleteKeptLinks()
}
