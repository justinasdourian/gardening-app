package com.gardeningapp.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Gives each planting an area instead of a square. Every planting, cleared and canceled ones included, becomes a
 * one-foot area in the same place (`column * 96`, `row * 96`, 96 by 96 units) that was planted, with its count kept.
 * The table is rebuilt, since SQLite can't drop the old columns and unique index in place. Crops get a nullable
 * sowing. See docs/decisions/planting-areas.md.
 */
internal val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `plantings_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`bedId` INTEGER NOT NULL, `areaLeft` INTEGER NOT NULL, `areaTop` INTEGER NOT NULL, " +
                "`areaWidth` INTEGER NOT NULL, `areaHeight` INTEGER NOT NULL, `cropId` INTEGER NOT NULL, " +
                "`variety` TEXT, `sowing` TEXT NOT NULL, `plantCount` INTEGER, `plantedDate` TEXT NOT NULL, " +
                "`removedDate` TEXT, `notes` TEXT, `isCanceled` INTEGER NOT NULL DEFAULT 0, " +
                "`clearedBedName` TEXT, `seedPacketId` INTEGER, " +
                "FOREIGN KEY(`bedId`) REFERENCES `beds`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`cropId`) REFERENCES `crops`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`seedPacketId`) REFERENCES `seed_packets`(`id`) ON UPDATE NO ACTION " +
                "ON DELETE RESTRICT )",
        )
        db.execSQL(
            "INSERT INTO `plantings_new` (`id`, `bedId`, `areaLeft`, `areaTop`, `areaWidth`, `areaHeight`, " +
                "`cropId`, `variety`, `sowing`, `plantCount`, `plantedDate`, `removedDate`, `notes`, " +
                "`isCanceled`, `clearedBedName`, `seedPacketId`) " +
                "SELECT `id`, `bedId`, `columnIndex` * 96, `rowIndex` * 96, 96, 96, `cropId`, `variety`, " +
                "'PLANTED', MAX(`plantCount`, 1), `plantedDate`, `removedDate`, `notes`, `isCanceled`, " +
                "`clearedBedName`, `seedPacketId` FROM `plantings`",
        )
        db.execSQL("DROP TABLE `plantings`")
        db.execSQL("ALTER TABLE `plantings_new` RENAME TO `plantings`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plantings_bedId` ON `plantings` (`bedId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plantings_cropId` ON `plantings` (`cropId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plantings_seedPacketId` ON `plantings` (`seedPacketId`)")
        db.execSQL("ALTER TABLE `crops` ADD COLUMN `sowing` TEXT")
    }
}
