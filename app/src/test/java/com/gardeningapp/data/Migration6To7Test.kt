package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Builds a real v6 database from the committed v6 schema JSON and opens it as v7, as [Migration5To6Test] does. The
 * migration reads the real date, so plans are dated far ahead and growing crops far back.
 */
@RunWith(RobolectricTestRunner::class)
class Migration6To7Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createV6Database(populate: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { v6 ->
            for (sql in schemaStatements()) v6.execSQL(sql)
            populate(v6)
            v6.version = 6
        }
    }

    private fun schemaStatements(): List<String> {
        val entities = JSONObject(File(V6_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
        return buildList {
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                add(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    add(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
        }
    }

    private fun openAsV7(): GardenDatabase = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
        .addMigrations(*GardenDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    /** A garden with every kind of row: sown, planted, planned, cleared, canceled, an archived bed and packets. */
    private fun populate(v6: SQLiteDatabase) {
        v6.execSQL("INSERT INTO beds VALUES (1, 'Herbs', 8, 4, 0, 0, 1, NULL)")
        v6.execSQL("INSERT INTO beds VALUES (2, 'Old bed', 2, 2, 10, 0, 0, '2026-06-01')")
        v6.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale'), (2, 'Peas', 'peas')")
        v6.execSQL(
            "INSERT INTO seed_packets (id, cropId, variety, year, amount, daysToMaturityMin, daysToMaturityMax) " +
                "VALUES (1, 1, 'Lacinato', 2025, 'LOW', 60, 75), (2, 2, NULL, NULL, 'FULL', NULL, NULL)",
        )
        v6.execSQL(
            "INSERT INTO plantings (id, bedId, areaLeft, areaTop, areaWidth, areaHeight, cropId, variety, sowing, " +
                "plantCount, plantedDate, removedDate, notes, isCanceled, clearedBedName, seedPacketId) VALUES " +
                // Growing, sown, with a packet that gives days to maturity.
                "(1, 1, 0, 0, 96, 96, 1, 'Lacinato', 'SOWN', NULL, '2024-04-01', NULL, 'Slow', 0, NULL, 1), " +
                // Growing, planted, with a packet that has no days.
                "(2, 1, 96, 0, 96, 96, 2, NULL, 'PLANTED', 6, '2024-04-30', NULL, NULL, 0, NULL, 2), " +
                // Planned, sown, without a packet.
                "(3, 1, 192, 0, 96, 96, 2, NULL, 'SOWN', NULL, '2099-03-01', NULL, NULL, 0, NULL, NULL), " +
                // Cleared, and a canceled plan.
                "(4, 1, 0, 96, 96, 96, 1, NULL, 'PLANTED', 1, '2024-03-01', '2024-05-01', NULL, 0, 'Herbs', NULL), " +
                "(5, 1, 0, 96, 96, 96, 2, NULL, 'PLANTED', 2, '2099-04-01', '2099-04-01', NULL, 1, 'Herbs', NULL), " +
                // In an archived bed.
                "(6, 2, 0, 0, 96, 96, 1, NULL, 'PLANTED', 4, '2024-04-10', '2024-05-30', NULL, 0, 'Old bed', NULL)",
        )
    }

    private suspend fun GardenDatabase.reminders(plantingId: Long) =
        reminderDao().getForPlanting(plantingId).associateBy { it.type }

    @Test
    fun `migrating marks plans planned and leaves the rest planted`() = runTest {
        createV6Database(::populate)
        val db = openAsV7()

        val planned = (1L..6L).filter { db.plantingDao().getById(it)?.isPlanned == true }

        assertEquals(listOf(3L, 5L), planned)
        assertEquals("Slow", db.plantingDao().getById(1)?.notes)
        assertNull(db.plantingDao().getById(1)?.harvestStartedDate)
        assertEquals(true, db.plantingDao().getById(1)?.isNotifying)
        db.close()
    }

    @Test
    fun `migrating gives growing plantings their reminders from the packet and the defaults`() = runTest {
        createV6Database(::populate)
        val db = openAsV7()

        val sown = db.reminders(1)
        val planted = db.reminders(2)

        assertEquals(setOf(ReminderType.Harvest, ReminderType.Thin, ReminderType.Fertilize), sown.keys)
        assertEquals(LocalDate.of(2024, 5, 31), sown[ReminderType.Harvest]?.dueDate)
        assertEquals(ReminderSource.Packet, sown[ReminderType.Harvest]?.source)
        assertEquals(LocalDate.of(2024, 4, 22), sown[ReminderType.Thin]?.dueDate)
        assertEquals(LocalDate.of(2024, 4, 29), sown[ReminderType.Fertilize]?.dueDate)
        assertEquals(14, sown[ReminderType.Fertilize]?.everyDays)
        assertEquals(setOf(ReminderType.Harvest, ReminderType.Fertilize), planted.keys)
        assertNull(planted[ReminderType.Harvest]?.dueDate)
        assertEquals(ReminderSource.Usual, planted[ReminderType.Harvest]?.source)
        db.close()
    }

    @Test
    fun `migrating gives a plan its Plant reminder and nothing to plantings that are gone`() = runTest {
        createV6Database(::populate)
        val db = openAsV7()

        val types = db.reminders(3).keys

        assertEquals(
            setOf(ReminderType.Plant, ReminderType.Harvest, ReminderType.Thin, ReminderType.Fertilize),
            types,
        )
        assertEquals(listOf(0, 0, 0), listOf(4L, 5L, 6L).map { db.reminders(it).size })
        db.close()
    }

    @Test
    fun `migrated data passes the foreign key check and reads through the repositories`() = runTest {
        createV6Database(::populate)
        val db = openAsV7()
        val reminders = ReminderRepository(db)

        db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
        assertEquals(9, reminders.observeReminders().first().size)
        assertEquals(21, reminders.settings.observeUsual().first()[ReminderType.Thin]?.days)
        db.close()
    }

    @Test
    fun `migrating treats yesterday and today as planted and tomorrow as planned`() = runTest {
        val today = LocalDate.now()
        createV6Database { v6 ->
            v6.execSQL("INSERT INTO beds VALUES (1, 'Herbs', 8, 4, 0, 0, 1, NULL)")
            v6.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale')")
            listOf(today.minusDays(1), today, today.plusDays(1)).forEachIndexed { index, day ->
                v6.execSQL(
                    "INSERT INTO plantings (id, bedId, areaLeft, areaTop, areaWidth, areaHeight, cropId, sowing, " +
                        "plantCount, plantedDate, isCanceled) VALUES " +
                        "(${index + 1}, 1, ${index * 96}, 0, 96, 96, 1, 'SOWN', NULL, '$day', 0)",
                )
            }
        }
        val db = openAsV7()

        val planned = (1L..3L).map { db.plantingDao().getById(it)?.isPlanned }

        assertEquals(listOf(false, false, true), planned)
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-6-7-test.db"

        // Gradle runs unit tests from the module directory.
        const val V6_SCHEMA = "schemas/com.gardeningapp.data.GardenDatabase/6.json"
    }
}
