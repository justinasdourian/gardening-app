package com.gardeningapp.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.gardeningapp.testFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

/** Builds a real v8 database from the committed v8 schema JSON and opens it as the iPhone app does. */
class Migration8To9Test {
    private val folder = NSTemporaryDirectory() + NSUUID().UUIDString

    @OptIn(ExperimentalForeignApi::class)
    private fun createV8Database(populate: (SQLiteConnection) -> Unit) {
        NSFileManager.defaultManager.createDirectoryAtPath(folder, true, null, null)
        val v8 = BundledSQLiteDriver().open("$folder/${GardenDatabase.NAME}")
        try {
            schemaStatements().forEach(v8::execSQL)
            populate(v8)
            v8.execSQL("PRAGMA user_version = 8")
        } finally {
            v8.close()
        }
    }

    private fun schemaStatements(): List<String> {
        // The schemas sit beside the sources, three folders up from the test resources.
        val schema = Json.parseToJsonElement(testFile("../../../schemas/com.gardeningapp.data.GardenDatabase/8.json"))
        return schema.jsonObject.getValue("database").jsonObject.getValue("entities").jsonArray.flatMap { element ->
            val entity = element.jsonObject
            val indices = entity["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
            val table = entity.getValue("tableName").jsonPrimitive.content
            (listOf(entity) + indices).map {
                it.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table)
            }
        }
    }

    @Test
    fun `a full garden comes through with no suggestion`() = runTest {
        createV8Database { v8 ->
            v8.execSQL("INSERT INTO beds VALUES (1, 'Herbs', 8, 4, 0, 0, 1, NULL)")
            v8.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale')")
            v8.execSQL(
                "INSERT INTO plantings (id, bedId, areaLeft, areaTop, areaWidth, areaHeight, cropId, sowing, " +
                    "plantCount, plantedDate, notes, isCanceled, isPlanned, isNotifying) VALUES " +
                    "(1, 1, 0, 0, 96, 96, 1, 'SOWN', NULL, '2026-04-01', 'Slow', 0, 0, 1)",
            )
        }
        val db = openGardenDatabase(folder)

        val planting = assertNotNull(db.plantingDao().getById(1))

        assertEquals("Slow", planting.notes)
        assertEquals(null, planting.suggestedZone)
        db.close()
    }

    @Test
    fun `an empty garden opens with no beds`() = runTest {
        createV8Database {}
        val db = openGardenDatabase(folder)

        assertEquals(emptyList(), db.bedDao().getActive())
        assertEquals(null, db.timingSuggestionDao().find("kale", "", Sowing.Sown, 7))
        db.close()
    }
}
