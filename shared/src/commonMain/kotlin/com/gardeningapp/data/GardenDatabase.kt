package com.gardeningapp.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import com.gardeningapp.data.dao.BedDao
import com.gardeningapp.data.dao.CropDao
import com.gardeningapp.data.dao.GardenDao
import com.gardeningapp.data.dao.HarvestDao
import com.gardeningapp.data.dao.OnlineDao
import com.gardeningapp.data.dao.PlantingDao
import com.gardeningapp.data.dao.RecordDao
import com.gardeningapp.data.dao.ReminderDao
import com.gardeningapp.data.dao.SeedPacketDao
import com.gardeningapp.data.dao.TimingSuggestionDao
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.GardenEntity
import com.gardeningapp.data.entity.HarvestEntity
import com.gardeningapp.data.entity.KeptLinkEntity
import com.gardeningapp.data.entity.OnlineCollectionEntity
import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedRecordEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.entity.SeedPacketEntity
import com.gardeningapp.data.entity.TimingSuggestionEntity
import com.gardeningapp.data.entity.UsualReminderEntity

/**
 * The app's local database. Every schema version bump needs a migration, added to the Android `MIGRATIONS` list and
 * the iPhone's builder, and a migration test. Never add a destructive fallback; see docs/decisions/data.md.
 */
@Database(
    entities = [
        BedEntity::class,
        CropEntity::class,
        PlantingEntity::class,
        SeedPacketEntity::class,
        ReminderEntity::class,
        UsualReminderEntity::class,
        SavedReminderEntity::class,
        HarvestEntity::class,
        TimingSuggestionEntity::class,
        GardenEntity::class,
        OnlineCollectionEntity::class,
        SavedRecordEntity::class,
        KeptLinkEntity::class,
    ],
    version = 10,
    exportSchema = true,
)
@TypeConverters(Converters::class)
@ConstructedBy(GardenDatabaseConstructor::class)
abstract class GardenDatabase : RoomDatabase() {
    abstract fun bedDao(): BedDao
    abstract fun cropDao(): CropDao
    abstract fun plantingDao(): PlantingDao
    abstract fun seedPacketDao(): SeedPacketDao
    abstract fun reminderDao(): ReminderDao
    abstract fun harvestDao(): HarvestDao
    abstract fun timingSuggestionDao(): TimingSuggestionDao
    abstract fun gardenDao(): GardenDao
    abstract fun recordDao(): RecordDao
    abstract fun onlineDao(): OnlineDao

    companion object {
        const val NAME = "garden.db"
    }
}

// Room generates the actual object for each target, which the compiler can't see from here.
@Suppress("NO_ACTUAL_FOR_EXPECT", "KotlinNoActualForExpect")
expect object GardenDatabaseConstructor : RoomDatabaseConstructor<GardenDatabase> {
    override fun initialize(): GardenDatabase
}
