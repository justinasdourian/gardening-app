package com.gardeningapp.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate

// The app's defaults when v7 shipped, copied so that changing a default later never changes this migration.
private const val THIN_DAYS = 21
private const val FERTILIZE_DAYS = 28
private const val FERTILIZE_EVERY_DAYS = 14

/**
 * Adds reminders. Canceled plans, and plantings still in a bed that are dated after the update day, become planned;
 * everything else counts as planted. Plantings in a bed get the reminders [ReminderSchedule] would have given them,
 * with the app's default timing. See docs/decisions/reminders.md.
 */
internal val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `plantings` ADD COLUMN `isPlanned` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `plantings` ADD COLUMN `harvestStartedDate` TEXT")
        db.execSQL("ALTER TABLE `plantings` ADD COLUMN `isNotifying` INTEGER NOT NULL DEFAULT 1")
        db.execSQL(
            "UPDATE `plantings` SET `isPlanned` = 1 " +
                "WHERE `isCanceled` = 1 OR (`removedDate` IS NULL AND `plantedDate` > ?)",
            arrayOf(LocalDate.now().toString()),
        )
        createTables(db)
        addReminders(db)
    }

    private fun createTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `saved_reminders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, `days` INTEGER NOT NULL, `everyDays` INTEGER)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `usual_reminders` (`type` TEXT NOT NULL, `isOn` INTEGER NOT NULL, " +
                "`days` INTEGER NOT NULL, `everyDays` INTEGER, PRIMARY KEY(`type`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `reminders` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`plantingId` INTEGER NOT NULL, `type` TEXT NOT NULL, `title` TEXT, `savedReminderId` INTEGER, " +
                "`dueDate` TEXT, `isFixedDate` INTEGER NOT NULL, `everyDays` INTEGER, `untilDate` TEXT, " +
                "`startingDays` INTEGER, `source` TEXT NOT NULL, `daysBefore` INTEGER NOT NULL, " +
                "`firstDoneDate` TEXT, `lastDoneDate` TEXT, `isFinished` INTEGER NOT NULL, " +
                "`isDismissed` INTEGER NOT NULL, `isReminding` INTEGER NOT NULL, `isKept` INTEGER NOT NULL, " +
                "FOREIGN KEY(`plantingId`) REFERENCES `plantings`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`savedReminderId`) REFERENCES `saved_reminders`(`id`) ON UPDATE NO ACTION " +
                "ON DELETE SET NULL )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_plantingId` ON `reminders` (`plantingId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_savedReminderId` ON `reminders` (`savedReminderId`)")
    }

    private fun addReminders(db: SupportSQLiteDatabase) {
        val insert = "INSERT INTO `reminders` (`plantingId`, `type`, `isFixedDate`, `dueDate`, `everyDays`, " +
            "`startingDays`, `source`, `daysBefore`, `isFinished`, `isDismissed`, `isReminding`, `isKept`) "
        val active = "FROM `plantings` p LEFT JOIN `seed_packets` s ON s.`id` = p.`seedPacketId` " +
            "WHERE p.`removedDate` IS NULL"
        db.execSQL(
            insert + "SELECT p.`id`, 'PLANT', 0, NULL, NULL, NULL, 'USUAL', 0, 0, 0, 1, 0 $active " +
                "AND p.`isPlanned` = 1",
        )
        // Adding a null number of days gives null, so a planting without packet days gets no date.
        db.execSQL(
            insert + "SELECT p.`id`, 'HARVEST', 0, date(p.`plantedDate`, '+' || s.`daysToMaturityMin` || ' days'), " +
                "NULL, s.`daysToMaturityMin`, " +
                "CASE WHEN s.`daysToMaturityMin` IS NULL THEN 'USUAL' ELSE 'PACKET' END, 0, 0, 0, 1, 0 $active",
        )
        val thin = THIN_DAYS
        db.execSQL(
            insert + "SELECT p.`id`, 'THIN', 0, date(p.`plantedDate`, '+$thin days'), NULL, $thin, 'USUAL', " +
                "0, 0, 0, 1, 0 $active AND p.`sowing` = 'SOWN'",
        )
        val fertilize = FERTILIZE_DAYS
        db.execSQL(
            insert + "SELECT p.`id`, 'FERTILIZE', 0, date(p.`plantedDate`, '+$fertilize days'), " +
                "$FERTILIZE_EVERY_DAYS, $fertilize, 'USUAL', 0, 0, 0, 1, 0 $active",
        )
    }
}
