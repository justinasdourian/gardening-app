package com.gardeningapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import com.gardeningapp.data.dao.BedDao
import com.gardeningapp.data.dao.CropDao
import com.gardeningapp.data.dao.HarvestDao
import com.gardeningapp.data.dao.PlantingDao
import com.gardeningapp.data.dao.ReminderDao
import com.gardeningapp.data.dao.SeedPacketDao
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.HarvestEntity
import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.entity.SeedPacketEntity
import com.gardeningapp.data.entity.UsualReminderEntity

/**
 * The app's local database. Every schema version bump needs a [Migration] in [MIGRATIONS]
 * and a migration test. Never add a destructive fallback; see docs/decisions/data.md.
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
    ],
    version = 8,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class GardenDatabase : RoomDatabase() {
    abstract fun bedDao(): BedDao
    abstract fun cropDao(): CropDao
    abstract fun plantingDao(): PlantingDao
    abstract fun seedPacketDao(): SeedPacketDao
    abstract fun reminderDao(): ReminderDao
    abstract fun harvestDao(): HarvestDao

    companion object {
        const val NAME = "garden.db"

        /** All schema migrations, oldest first. */
        val MIGRATIONS: Array<Migration> =
            arrayOf(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
            )

        fun build(context: Context): GardenDatabase =
            Room.databaseBuilder(context.applicationContext, GardenDatabase::class.java, NAME)
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
