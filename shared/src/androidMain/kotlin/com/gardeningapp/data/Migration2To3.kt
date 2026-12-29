package com.gardeningapp.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds planting history: notes, a canceled flag and the bed's name at clearing. Every cleared planting gets
 * its bed's current name, the best name known. Plantings removed the day they were planted are marked canceled,
 * because before this version a canceled plan and a same-day pull looked the same; see docs/decisions/data.md.
 */
internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `plantings` ADD COLUMN `notes` TEXT")
        db.execSQL("ALTER TABLE `plantings` ADD COLUMN `isCanceled` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `plantings` ADD COLUMN `clearedBedName` TEXT")
        db.execSQL(
            "UPDATE `plantings` SET `clearedBedName` = " +
                "(SELECT `name` FROM `beds` WHERE `beds`.`id` = `plantings`.`bedId`) WHERE `removedDate` IS NOT NULL",
        )
        db.execSQL("UPDATE `plantings` SET `isCanceled` = 1 WHERE `removedDate` = `plantedDate`")
    }
}
