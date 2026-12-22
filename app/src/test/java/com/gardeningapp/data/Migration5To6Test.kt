package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Builds a real v5 database from the committed v5 schema JSON and opens it as v6, as [Migration4To5Test] does. */
@RunWith(RobolectricTestRunner::class)
class Migration5To6Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createV5Database(populate: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { v5 ->
            for (sql in schemaStatements()) v5.execSQL(sql)
            populate(v5)
            v5.version = 5
        }
    }

    private fun schemaStatements(): List<String> {
        val entities = JSONObject(File(V5_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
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

    private fun openAsV6(): GardenDatabase = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
        .addMigrations(*GardenDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    private fun populate(v5: SQLiteDatabase) {
        v5.execSQL("INSERT INTO beds VALUES (1, 'Herbs', 8, 4, 0, 0, 1, NULL)")
        v5.execSQL("INSERT INTO beds VALUES (2, 'Old bed', 2, 2, 10, 0, 0, '2026-06-01')")
        v5.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale'), (2, 'Peas', 'peas')")
        v5.execSQL(
            "INSERT INTO seed_packets (id, cropId, variety, year, amount, seedCount, source, notes) " +
                "VALUES (1, 1, 'Lacinato', 2025, 'LOW', 30, 'Baker Creek', 'Slow start')",
        )
        v5.execSQL(
            "INSERT INTO plantings (id, bedId, rowIndex, columnIndex, cropId, variety, plantCount, plantedDate, " +
                "removedDate, activeMarker, notes, isCanceled, clearedBedName, seedPacketId) VALUES " +
                // Active, with a packet and notes, in a turned bed.
                "(1, 1, 5, 2, 1, 'Lacinato', 3, '2026-04-01', NULL, 1, 'Slow start', 0, NULL, 1), " +
                // Planned, no packet or notes.
                "(2, 1, 0, 0, 2, NULL, 12, '2027-03-01', NULL, 1, NULL, 0, NULL, NULL), " +
                // Cleared, then something else planted in the same square.
                "(3, 1, 7, 3, 1, NULL, 1, '2026-03-01', '2026-05-01', NULL, 'Bolted', 0, 'Herbs', NULL), " +
                "(4, 1, 7, 3, 2, 'Sugar Snap', 8, '2026-05-02', NULL, 1, NULL, 0, NULL, NULL), " +
                // Canceled plan.
                "(5, 1, 1, 1, 2, NULL, 2, '2027-04-01', '2027-04-01', NULL, NULL, 1, 'Herbs', NULL), " +
                // In an archived bed.
                "(6, 2, 1, 0, 1, NULL, 4, '2026-04-10', '2026-05-30', NULL, NULL, 0, 'Old bed', NULL), " +
                // A bad row with no plants, which the migration raises to one.
                "(7, 2, 0, 1, 2, NULL, 0, '2026-04-10', '2026-05-30', NULL, NULL, 0, 'Old bed', NULL)",
        )
    }

    @Test
    fun `migrating turns every planting into a one foot area in the same place`() = runTest {
        createV5Database(::populate)
        val db = openAsV6()

        val plantings = db.plantingDao()

        assertEquals(BedArea(192, 480, 96, 96), plantings.getById(1)?.area)
        assertEquals(BedArea(0, 0, 96, 96), plantings.getById(2)?.area)
        assertEquals(BedArea(288, 672, 96, 96), plantings.getById(3)?.area)
        assertEquals(BedArea(288, 672, 96, 96), plantings.getById(4)?.area)
        assertEquals(BedArea(96, 96, 96, 96), plantings.getById(5)?.area)
        assertEquals(BedArea(0, 96, 96, 96), plantings.getById(6)?.area)
        db.close()
    }

    @Test
    fun `migrating keeps counts, dates, notes, packet links and marks every planting planted`() = runTest {
        createV5Database(::populate)
        val db = openAsV6()
        val plantings = db.plantingDao()

        val growing = checkNotNull(plantings.getById(1))
        val planned = checkNotNull(plantings.getById(2))
        val cleared = checkNotNull(plantings.getById(3))
        val canceled = checkNotNull(plantings.getById(5))

        assertEquals(Sowing.Planted, growing.sowing)
        assertEquals(3, growing.plantCount)
        assertEquals("Lacinato", growing.variety)
        assertEquals(LocalDate.of(2026, 4, 1), growing.plantedDate)
        assertEquals("Slow start", growing.notes)
        assertEquals(1L, growing.seedPacketId)
        assertEquals(12, planned.plantCount)
        assertNull(planned.seedPacketId)
        assertEquals(LocalDate.of(2026, 5, 1), cleared.removedDate)
        assertEquals("Bolted", cleared.notes)
        assertEquals(1, plantings.getById(7)?.plantCount)
        assertEquals(true, canceled.isCanceled)
        assertEquals("Herbs", canceled.clearedBedName)
        assertEquals(7, (1L..7L).count { plantings.getById(it)?.sowing == Sowing.Planted })
        db.close()
    }

    @Test
    fun `migrating leaves every crop without a remembered sowing and keeps beds and packets`() = runTest {
        createV5Database(::populate)
        val db = openAsV6()

        assertNull(db.cropDao().getById(1)?.sowing)
        assertNull(db.cropDao().getById(2)?.sowing)
        assertEquals("Lacinato", db.seedPacketDao().getById(1)?.variety)
        assertEquals(1, db.bedDao().getById(1)?.quarterTurns)
        assertEquals(LocalDate.of(2026, 6, 1), db.bedDao().getById(2)?.archivedDate)
        db.close()
    }

    @Test
    fun `migrated plantings pass the foreign key check and the overlap rule still holds`() = runTest {
        createV5Database(::populate)
        val db = openAsV6()
        val repo = GardenRepository(db, preferences)

        db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
        assertFailsWith<AreaOverlapException> {
            repo.plant(
                1,
                BedArea.foot(row = 5, column = 2),
                "Kale",
                plantedDate = today,
                seedPacketId = null,
                today = today,
            )
        }
        db.close()
    }

    private val preferencesScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val preferences = PreferenceDataStoreFactory.create(
        scope = preferencesScope,
        produceFile = { File.createTempFile("migration", ".preferences_pb").also { it.delete() } },
    )
    private val today = LocalDate.of(2026, 12, 1)

    @After
    fun stopPreferences() = preferencesScope.cancel()

    private companion object {
        const val DB_NAME = "migration-5-6-test.db"

        // Gradle runs unit tests from the module directory.
        const val V5_SCHEMA = "schemas/com.gardeningapp.data.GardenDatabase/5.json"
    }
}
