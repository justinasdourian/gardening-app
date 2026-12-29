package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.entity.TimingSuggestionEntity
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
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

    /** Every row of every version 8 table, as text. */
    private fun dump(): Map<String, List<List<String?>>> {
        val file = context.getDatabasePath(DB_NAME)
        return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            V8Tables.associateWith { table ->
                db.rawQuery("SELECT * FROM $table ORDER BY 1", null).use { rows ->
                    List(rows.count) { row ->
                        rows.moveToPosition(row)
                        List(rows.columnCount) { rows.getString(it) }
                    }
                }
            }
        }
    }

    private fun openAsV9(): GardenDatabase = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
        .addMigrations(*GardenDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    @Test
    fun `a full garden comes through with every value unchanged and no suggestion`() = runTest {
        createV8Database { v8 -> FullV8Garden.forEach(v8::execSQL) }
        val before = dump()

        val db = openAsV9()
        val planting = assertNotNull(db.plantingDao().getById(1))
        db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
        db.close()

        assertEquals(null, planting.suggestedZone)
        val after = dump()
        for (table in V8Tables) {
            val rows = before.getValue(table)
            assertTrue(rows.isNotEmpty(), "$table is empty")
            // Columns version 9 added come last.
            assertEquals(rows, after.getValue(table).map { it.take(rows.first().size) }, table)
        }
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
