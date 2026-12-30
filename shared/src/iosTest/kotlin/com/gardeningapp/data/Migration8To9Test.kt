package com.gardeningapp.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.gardeningapp.testFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.first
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

    /** Every row of every version 8 table, as text. */
    private fun dump(): Map<String, List<List<String?>>> {
        val db = BundledSQLiteDriver().open("$folder/${GardenDatabase.NAME}")
        try {
            return V8Tables.associateWith { table ->
                val rows = db.prepare("SELECT * FROM $table ORDER BY 1")
                try {
                    buildList {
                        while (rows.step()) {
                            add(List(rows.getColumnCount()) { if (rows.isNull(it)) null else rows.getText(it) })
                        }
                    }
                } finally {
                    rows.close()
                }
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `a full garden comes through with every value unchanged and no suggestion`() = runTest {
        createV8Database { v8 -> FullV8Garden.forEach(v8::execSQL) }
        val before = dump()

        val db = openGardenDatabase(folder)
        val planting = assertNotNull(db.plantingDao().getById(1))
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
    fun `an empty garden opens with no beds`() = runTest {
        createV8Database {}
        val db = openGardenDatabase(folder)

        assertEquals(emptyList(), db.bedDao().observeActive().first())
        assertEquals(null, db.timingSuggestionDao().find("kale", "", Sowing.Sown, 7))
        db.close()
    }
}
