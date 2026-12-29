package com.gardeningapp.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds the harvest log. No existing row changes. */
internal val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `harvests` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`plantingId` INTEGER NOT NULL, `date` TEXT NOT NULL, `details` TEXT, " +
                "FOREIGN KEY(`plantingId`) REFERENCES `plantings`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_harvests_plantingId` ON `harvests` (`plantingId`)")
    }
}
