package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Builds a real v2 database from the committed v2 schema JSON and opens it as v3. Room's post-migration check
 * fails the open if the migrated tables differ from the v3 entities. See [MigrationTest] for why
 * MigrationTestHelper isn't used.
 */
@RunWith(RobolectricTestRunner::class)
class Migration2To3Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createV2Database(populate: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { v2 ->
            for (sql in schemaStatements()) v2.execSQL(sql)
            populate(v2)
            v2.version = 2
        }
    }

    private fun schemaStatements(): List<String> {
        val entities = JSONObject(File(V2_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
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

    private fun SQLiteDatabase.insertPlanting(id: Int, bedId: Int, planted: String, removed: String?) {
        execSQL(
            "INSERT INTO plantings (id, bedId, rowIndex, columnIndex, cropId, variety, plantCount, plantedDate, " +
                "removedDate, activeMarker) VALUES ($id, $bedId, $id, 0, 1, NULL, 1, '$planted', " +
                "${removed?.let { "'$it'" }}, ${if (removed == null) "1" else "NULL"})",
        )
    }

    private fun openAsV3(): GardenDatabase = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
        .addMigrations(*GardenDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    @Test
    fun `migrating keeps every planting and backfills the bed name and canceled flag`() = runTest {
        createV2Database { v2 ->
            v2.execSQL("INSERT INTO beds VALUES (1, 'Herbs', 4, 4, 0, 0, 0, NULL)")
            v2.execSQL("INSERT INTO beds VALUES (2, 'Old bed', 4, 4, 10, 0, 0, '2026-06-01')")
            v2.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale')")
            v2.insertPlanting(id = 1, bedId = 1, planted = "2026-04-01", removed = null)
            v2.insertPlanting(id = 2, bedId = 1, planted = "2026-03-01", removed = "2026-05-01")
            v2.insertPlanting(id = 3, bedId = 1, planted = "2026-05-10", removed = "2026-05-10")
            v2.insertPlanting(id = 4, bedId = 2, planted = "2026-02-01", removed = "2026-04-01")
        }
        val db = openAsV3()

        val rows = db.plantingDao().observeHistory(LocalDate.of(2026, 12, 1)).first().associateBy { it.planting.id }

        assertEquals(setOf(1L, 2L, 4L), rows.keys)
        assertNull(rows.getValue(1).planting.clearedBedName)
        assertEquals("Herbs", rows.getValue(1).bedName)
        assertEquals("Herbs", rows.getValue(2).planting.clearedBedName)
        assertEquals("Old bed", rows.getValue(4).planting.clearedBedName)
        assertTrue(rows.values.none { it.planting.isCanceled || it.planting.notes != null })
        assertEquals(true, db.plantingDao().getById(3)?.isCanceled)
        db.close()
    }

    @Test
    fun `a future-dated canceled plan is flagged and the active crop is not`() = runTest {
        createV2Database { v2 ->
            v2.execSQL("INSERT INTO beds VALUES (1, 'Herbs', 4, 4, 0, 0, 0, NULL)")
            v2.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale')")
            v2.insertPlanting(id = 1, bedId = 1, planted = "2027-03-01", removed = "2027-03-01")
            v2.insertPlanting(id = 2, bedId = 1, planted = "2026-04-01", removed = null)
        }
        val db = openAsV3()

        assertTrue(checkNotNull(db.plantingDao().getById(1)).isCanceled)
        assertFalse(checkNotNull(db.plantingDao().getById(2)).isCanceled)
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-2-3-test.db"

        // Gradle runs unit tests from the module directory.
        const val V2_SCHEMA = "schemas/com.gardeningapp.data.GardenDatabase/2.json"
    }
}
