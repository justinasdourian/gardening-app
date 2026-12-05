package com.gardeningapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import com.gardeningapp.data.dao.BedDao
import com.gardeningapp.data.dao.CropDao
import com.gardeningapp.data.dao.PlantingDao
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.PlantingEntity

/**
 * The app's local database.
 *
 * Schema rules (see docs/decisions.md):
 * - Every version's schema is exported to app/schemas and committed; CI fails otherwise.
 * - Every version bump ships a [Migration] in [MIGRATIONS] plus a migration test.
 * - Never use fallbackToDestructiveMigration: Auto Backup can restore an old database
 *   into a newer app, and a destructive fallback would wipe the garden.
 */
@Database(
    entities = [BedEntity::class, CropEntity::class, PlantingEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class GardenDatabase : RoomDatabase() {
    abstract fun bedDao(): BedDao
    abstract fun cropDao(): CropDao
    abstract fun plantingDao(): PlantingDao

    companion object {
        const val NAME = "garden.db"

        /** All schema migrations, oldest first. Empty until version 2. */
        val MIGRATIONS: Array<Migration> = emptyArray()

        fun build(context: Context): GardenDatabase =
            Room.databaseBuilder(context.applicationContext, GardenDatabase::class.java, NAME)
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
