package com.gardeningapp.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Adds seed packets and an optional link from each planting to the packet it came from. Existing plantings are
 * unlinked. The link is added with ALTER, which SQLite allows for a nullable foreign key; see docs/decisions/data.md.
 */
internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `seed_packets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`cropId` INTEGER NOT NULL, `variety` TEXT, `year` INTEGER, `amount` TEXT NOT NULL, " +
                "`seedCount` INTEGER, `source` TEXT, `notes` TEXT, `amountPromptedOn` TEXT, " +
                "FOREIGN KEY(`cropId`) REFERENCES `crops`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_seed_packets_cropId` ON `seed_packets` (`cropId`)")
        db.execSQL(
            "ALTER TABLE `plantings` ADD COLUMN `seedPacketId` INTEGER " +
                "REFERENCES `seed_packets`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plantings_seedPacketId` ON `plantings` (`seedPacketId`)")
    }
}
