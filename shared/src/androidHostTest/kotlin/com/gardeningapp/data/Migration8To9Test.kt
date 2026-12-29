package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.entity.TimingSuggestionEntity
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Builds a real v8 database from the committed v8 schema JSON and opens it as v9. */
@RunWith(RobolectricTestRunner::class)
class Migration8To9Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createV8Database(populate: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { v8 ->
            for (sql in schemaStatements()) v8.execSQL(sql)
            populate(v8)
            v8.version = 8
        }
    }

    private fun schemaStatements(): List<String> {
        val entities = JSONObject(File(V8_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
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

    private fun populate(v8: SQLiteDatabase) {
        v8.execSQL("INSERT INTO beds VALUES (1, 'Herbs', 8, 4, 0, 0, 1, NULL)")
        v8.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale')")
        v8.execSQL(
            "INSERT INTO plantings (id, bedId, areaLeft, areaTop, areaWidth, areaHeight, cropId, sowing, " +
                "plantCount, plantedDate, notes, isCanceled, isPlanned, isNotifying) VALUES " +
                "(1, 1, 0, 0, 96, 96, 1, 'SOWN', NULL, '2026-04-01', 'Slow', 0, 0, 1)",
        )
        v8.execSQL("INSERT INTO harvests (plantingId, date) VALUES (1, '2026-06-01')")
    }

    private fun openAsV9(): GardenDatabase = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
        .addMigrations(*GardenDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    @Test
    fun `a full garden comes through with no suggestion`() = runTest {
        createV8Database(::populate)
        val db = openAsV9()

        val planting = assertNotNull(db.plantingDao().getById(1))

        assertEquals("Slow", planting.notes)
        assertEquals(null, planting.suggestedZone)
        assertEquals(1, db.harvestDao().getForPlanting(1).size)
        db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
        db.close()
    }

    @Test
    fun `an empty garden can save a suggestion`() = runTest {
        createV8Database {}
        val db = openAsV9()
        val saved = TimingSuggestionEntity("kale", "", Sowing.Sown, 7, 60, 14, null, null)

        db.timingSuggestionDao().upsert(saved)

        assertEquals(saved, db.timingSuggestionDao().find("kale", "", Sowing.Sown, 7))
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-8-9-test.db"

        // Gradle runs unit tests from the module directory.
        const val V8_SCHEMA = "schemas/com.gardeningapp.data.GardenDatabase/8.json"
    }
}
