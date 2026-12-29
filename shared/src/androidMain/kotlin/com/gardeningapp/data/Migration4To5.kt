package com.gardeningapp.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the growing-info columns to seed packets. Existing packets get nulls. */
internal val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("daysToMaturityMin", "daysToMaturityMax", "daysToEmergeMin", "daysToEmergeMax").forEach {
            db.execSQL("ALTER TABLE `seed_packets` ADD COLUMN `$it` INTEGER")
        }
        listOf("plantingDepth", "spacing").forEach {
            db.execSQL("ALTER TABLE `seed_packets` ADD COLUMN `$it` TEXT")
        }
    }
}
