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
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID

/** Builds a real v9 database from the committed v9 schema JSON and opens it as the iPhone app does. */
class Migration9To10Test {
    private val folder = NSTemporaryDirectory() + NSUUID().UUIDString

    @OptIn(ExperimentalForeignApi::class)
    private fun createV9Database(populate: (SQLiteConnection) -> Unit) {
        NSFileManager.defaultManager.createDirectoryAtPath(folder, true, null, null)
        val v9 = BundledSQLiteDriver().open("$folder/${GardenDatabase.NAME}")
        try {
            schemaStatements().forEach(v9::execSQL)
            populate(v9)
            v9.execSQL("PRAGMA user_version = 9")
        } finally {
            v9.close()
        }
    }

    private fun schemaStatements(): List<String> {
        // The schemas sit beside the sources, three folders up from the test resources.
        val schema = Json.parseToJsonElement(testFile("../../../schemas/com.gardeningapp.data.GardenDatabase/9.json"))
        return schema.jsonObject.getValue("database").jsonObject.getValue("entities").jsonArray.flatMap { element ->
            val entity = element.jsonObject
            val indices = entity["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
            val table = entity.getValue("tableName").jsonPrimitive.content
            (listOf(entity) + indices).map {
                it.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table)
            }
        }
    }

    private fun rows(sql: String): List<List<String?>> {
        val db = BundledSQLiteDriver().open("$folder/${GardenDatabase.NAME}")
        try {
            val statement = db.prepare(sql)
            try {
                return buildList {
                    while (statement.step()) {
                        add(
                            List(statement.getColumnCount()) {
                                if (statement.isNull(it)) null else statement.getText(it)
                            },
                        )
                    }
                }
            } finally {
                statement.close()
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `a full garden comes through with every value unchanged in one garden`() = runTest {
        createV9Database { v9 -> FullV9Garden.forEach(v9::execSQL) }
        val before = V9Tables.associateWith { rows("SELECT * FROM $it ORDER BY 1") }

        val db = openGardenDatabase(folder)
        val garden = db.gardenDao().getActive().single()
        db.close()

        assertEquals("My garden", garden.name)
        for (table in V9Tables) {
            val old = before.getValue(table)
            assertTrue(old.isNotEmpty(), "$table is empty")
            // Columns version 10 added come last.
            assertEquals(old, rows("SELECT * FROM $table ORDER BY 1").map { it.take(old.first().size) }, table)
        }
        // The plantings still point at their rebuilt beds.
        assertEquals(emptyList(), rows("PRAGMA foreign_key_check"))
        assertEquals(listOf(listOf<String?>("ok")), rows("PRAGMA integrity_check"))
        val ids = rows("SELECT uid FROM beds UNION ALL SELECT uid FROM plantings").map { assertNotNull(it.single()) }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `an empty garden opens with no garden`() = runTest {
        createV9Database {}
        val db = openGardenDatabase(folder)

        assertEquals(emptyList(), db.gardenDao().getActive())
        db.close()
    }
}
