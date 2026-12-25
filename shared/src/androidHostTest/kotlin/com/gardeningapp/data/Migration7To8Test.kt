package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.entity.HarvestEntity
import java.io.File
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Builds a real v7 database from the committed v7 schema JSON and opens it as v8. */
@RunWith(RobolectricTestRunner::class)
class Migration7To8Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createV7Database(populate: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { v7 ->
            for (sql in schemaStatements()) v7.execSQL(sql)
            populate(v7)
            v7.version = 7
        }
    }

    private fun schemaStatements(): List<String> {
        val entities = JSONObject(File(V7_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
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

    /** Growing, harvesting, planned, cleared and canceled, in that order. */
    private fun populate(v7: SQLiteDatabase) {
        v7.execSQL("INSERT INTO beds VALUES (1, 'Herbs', 8, 4, 0, 0, 1, NULL)")
        v7.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale')")
        v7.execSQL(
            "INSERT INTO plantings (id, bedId, areaLeft, areaTop, areaWidth, areaHeight, cropId, sowing, " +
                "plantCount, plantedDate, removedDate, notes, isCanceled, clearedBedName, isPlanned, " +
                "harvestStartedDate, isNotifying) VALUES " +
                "(1, 1, 0, 0, 96, 96, 1, 'SOWN', NULL, '2026-04-01', NULL, 'Slow', 0, NULL, 0, NULL, 1), " +
                "(2, 1, 96, 0, 96, 96, 1, 'PLANTED', 2, '2026-04-01', NULL, NULL, 0, NULL, 0, '2026-06-02', 1), " +
                "(3, 1, 192, 0, 96, 96, 1, 'SOWN', NULL, '2099-03-01', NULL, NULL, 0, NULL, 1, NULL, 1), " +
                "(4, 1, 0, 96, 96, 96, 1, 'PLANTED', 1, '2026-03-01', '2026-05-01', NULL, 0, 'Herbs', 0, NULL, 0), " +
                "(5, 1, 0, 96, 96, 96, 1, 'PLANTED', 1, '2099-04-01', '2099-04-01', NULL, 1, 'Herbs', 1, NULL, 1)",
        )
    }

    private fun openAsV8(): GardenDatabase = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
        .addMigrations(*GardenDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    private suspend fun GardenDatabase.plantings() = (1L..5L).map { requireNotNull(plantingDao().getById(it)) }

    @Test
    fun `plantings come through unchanged, start day included`() = runTest {
        createV7Database(::populate)
        val db = openAsV8()

        val plantings = db.plantings()

        assertEquals(listOf(null, "2026-06-02", null, null, null), plantings.map { it.harvestStartedDate?.toString() })
        assertEquals(listOf(false, false, true, false, true), plantings.map { it.isPlanned })
        assertEquals(listOf(null, null, null, "2026-05-01", "2099-04-01"), plantings.map { it.removedDate?.toString() })
        assertEquals("Slow", plantings.first().notes)
        db.close()
    }

    @Test
    fun `the harvest log starts empty and takes a row`() = runTest {
        createV7Database(::populate)
        val db = openAsV8()

        val before = db.harvestDao().getForPlanting(2)
        db.harvestDao().insert(HarvestEntity(plantingId = 2, date = LocalDate(2026, 6, 3)))

        assertEquals(emptyList(), before)
        assertEquals(1, db.harvestDao().getForPlanting(2).size)
        db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-7-8-test.db"

        // Gradle runs unit tests from the module directory.
        const val V7_SCHEMA = "schemas/com.gardeningapp.data.GardenDatabase/7.json"
    }
}
