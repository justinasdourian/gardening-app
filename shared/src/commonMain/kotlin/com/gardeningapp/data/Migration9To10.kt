package com.gardeningapp.data

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** A random version 4 UUID, worked out again for every row. */
private const val NEW_UID = "lower(hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-4' || " +
    "substr(hex(randomblob(2)), 2) || '-' || substr('89AB', abs(random() % 4) + 1, 1) || " +
    "substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))"

/**
 * A version 7 UUID whose time is the row's number, so existing harvests sort in the order she logged them, ahead of
 * every one logged from now on. See [newHarvestUid].
 */
private const val ORDERED_UID = "lower(printf('%08x-%04x', `id` / 65536, `id` % 65536) || '-7' || " +
    "substr(hex(randomblob(2)), 2) || '-' || substr('89AB', abs(random() % 4) + 1, 1) || " +
    "substr(hex(randomblob(2)), 2) || '-' || hex(randomblob(6)))"

/** The tables that only gain a `uid`. Beds are rebuilt, and gardens start with one. */
private val UidTables = listOf("crops", "plantings", "seed_packets", "reminders", "saved_reminders", "harvests")

/**
 * Gives every row a permanent ID, puts every bed in one garden, and adds what saving online will need, for both
 * phones. No existing value changes. See docs/decisions/accounts.md.
 */
internal val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(connection: SQLiteConnection) {
        connection.addGardens()
        connection.moveBedsIntoGarden()
        for (table in UidTables) {
            connection.execSQL("ALTER TABLE `$table` ADD COLUMN `uid` TEXT NOT NULL DEFAULT ''")
            connection.execSQL("UPDATE `$table` SET `uid` = ${if (table == "harvests") ORDERED_UID else NEW_UID}")
            connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_${table}_uid` ON `$table` (`uid`)")
        }
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `online_collections` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                "`accountId` TEXT NOT NULL, `changeNumber` INTEGER NOT NULL, `savedAt` TEXT, PRIMARY KEY(`id`))",
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `saved_records` (`collectionId` TEXT NOT NULL, `recordId` TEXT NOT NULL, " +
                "`kind` TEXT NOT NULL, `fingerprint` TEXT NOT NULL, `changeNumber` INTEGER NOT NULL, " +
                "`sentFingerprint` TEXT, PRIMARY KEY(`collectionId`, `recordId`))",
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `kept_links` (`recordId` TEXT NOT NULL, `targetId` TEXT NOT NULL, " +
                "PRIMARY KEY(`recordId`))",
        )
    }
}

private fun SQLiteConnection.addGardens() {
    execSQL(
        "CREATE TABLE IF NOT EXISTS `gardens` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`name` TEXT NOT NULL, `zipCode` TEXT, `zone` TEXT, `createdDate` TEXT NOT NULL, `removedDate` TEXT, " +
            "`uid` TEXT NOT NULL DEFAULT '')",
    )
    execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_gardens_uid` ON `gardens` (`uid`)")
    // Without beds there is nothing to hold, and the app makes the first garden when something needs it.
    execSQL(
        "INSERT INTO `gardens` (`name`, `createdDate`, `uid`) " +
            "SELECT '${GardenList.FIRST_NAME}', date('now', 'localtime'), $NEW_UID " +
            "WHERE EXISTS (SELECT 1 FROM `beds`)",
    )
}

/**
 * Rebuilds `beds`, as SQLite can't add a required link to a table. Foreign keys are still off during a migration, so
 * the plantings that point at it stay.
 */
private fun SQLiteConnection.moveBedsIntoGarden() {
    execSQL(
        "CREATE TABLE IF NOT EXISTS `beds_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
            "`name` TEXT NOT NULL, `rowCount` INTEGER NOT NULL, `columnCount` INTEGER NOT NULL, " +
            "`yardX` INTEGER NOT NULL, `yardY` INTEGER NOT NULL, `quarterTurns` INTEGER NOT NULL, " +
            "`archivedDate` TEXT, `gardenId` INTEGER NOT NULL, `uid` TEXT NOT NULL DEFAULT '', " +
            "FOREIGN KEY(`gardenId`) REFERENCES `gardens`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
    )
    execSQL(
        "INSERT INTO `beds_new` SELECT `id`, `name`, `rowCount`, `columnCount`, `yardX`, `yardY`, `quarterTurns`, " +
            "`archivedDate`, (SELECT `id` FROM `gardens`), $NEW_UID FROM `beds`",
    )
    // The new table counts on from the old one, so a deleted bed's number is never handed out again.
    execSQL("DELETE FROM sqlite_sequence WHERE name = 'beds_new'")
    execSQL("INSERT INTO sqlite_sequence (name, seq) SELECT 'beds_new', seq FROM sqlite_sequence WHERE name = 'beds'")
    execSQL("DROP TABLE `beds`")
    execSQL("ALTER TABLE `beds_new` RENAME TO `beds`")
    execSQL("CREATE INDEX IF NOT EXISTS `index_beds_gardenId` ON `beds` (`gardenId`)")
    execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_beds_uid` ON `beds` (`uid`)")
}
