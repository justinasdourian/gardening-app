package com.gardeningapp.data

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** Adds timing suggestions, for both phones. No existing value changes. */
internal val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `timing_suggestions` (`crop` TEXT NOT NULL, `variety` TEXT NOT NULL, " +
                "`sowing` TEXT NOT NULL, `zone` INTEGER NOT NULL, `daysToHarvest` INTEGER NOT NULL, " +
                "`thinAtDays` INTEGER, `fertilizeStartDays` INTEGER, `fertilizeEveryDays` INTEGER, " +
                "PRIMARY KEY(`crop`, `variety`, `sowing`, `zone`))",
        )
        connection.execSQL("ALTER TABLE `plantings` ADD COLUMN `suggestedZone` TEXT")
    }
}
