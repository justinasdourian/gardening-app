package com.gardeningapp.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The yard map starts from a clean slate, per the multi-bed PRD: v1 data is discarded, and `beds`
 * is rebuilt with a yard position, a rotation and an archived date.
 */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM plantings")
        db.execSQL("DELETE FROM crops")
        db.execSQL("DROP TABLE beds")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `beds` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `rowCount` INTEGER NOT NULL, `columnCount` INTEGER NOT NULL, " +
                "`yardX` INTEGER NOT NULL, `yardY` INTEGER NOT NULL, `quarterTurns` INTEGER NOT NULL, " +
                "`archivedDate` TEXT)",
        )
    }
}
