package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.entity.BedEntity
import com.gardeningapp.data.entity.HarvestEntity
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Builds a real v9 database from the committed v9 schema JSON and opens it as v10. */
@RunWith(RobolectricTestRunner::class)
class Migration9To10Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createV9Database(populate: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { v9 ->
            for (sql in schemaStatements()) v9.execSQL(sql)
            populate(v9)
            v9.version = 9
        }
    }

    private fun schemaStatements(): List<String> {
        val entities = JSONObject(File(V9_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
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

    private fun rows(sql: String): List<List<String?>> {
        val file = context.getDatabasePath(DB_NAME)
        return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.rawQuery(sql, null).use { rows ->
                List(rows.count) { row ->
                    rows.moveToPosition(row)
                    List(rows.columnCount) { rows.getString(it) }
                }
            }
        }
    }

    private fun openAsV10(): GardenDatabase = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
        .addMigrations(*GardenDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    /** Opening runs the migration, and Room checks the tables against the entities. */
    private fun upgrade() = openAsV10().also { it.openHelper.writableDatabase }

    @Test
    fun `a full garden comes through with every value unchanged`() {
        createV9Database { v9 -> FullV9Garden.forEach(v9::execSQL) }
        val before = V9Tables.associateWith { rows("SELECT * FROM $it ORDER BY 1") }

        upgrade().close()

        for (table in V9Tables) {
            val old = before.getValue(table)
            assertTrue(old.isNotEmpty(), "$table is empty")
            // Columns version 10 added come last.
            val new = rows("SELECT * FROM $table ORDER BY 1").map { it.take(old.first().size) }
            assertEquals(old, new, table)
        }
        assertEquals(emptyList(), rows("PRAGMA foreign_key_check"))
        assertEquals(listOf(listOf<String?>("ok")), rows("PRAGMA integrity_check"))
    }

    @Test
    fun `every bed lands in one garden called My garden`() {
        createV9Database { v9 -> FullV9Garden.forEach(v9::execSQL) }

        upgrade().close()

        val garden = rows("SELECT id, name, zipCode, zone, removedDate, createdDate FROM gardens").single()
        assertEquals(listOf("My garden", null, null, null), garden.subList(1, 5))
        assertTrue(Regex("\\d{4}-\\d{2}-\\d{2}").matches(assertNotNull(garden[5])))
        assertEquals(listOf(listOf(garden[0]), listOf(garden[0])), rows("SELECT gardenId FROM beds ORDER BY id"))
    }

    @Test
    fun `every row gets its own permanent ID`() {
        createV9Database { v9 -> FullV9Garden.forEach(v9::execSQL) }

        upgrade().close()

        val ids = UidTables.flatMap { table -> rows("SELECT uid FROM $table").map { assertNotNull(it.single()) } }
        assertEquals(ids.size, ids.toSet().size)
        for (id in ids) assertTrue(RANDOM_UUID.matches(id), id)
    }

    @Test
    fun `old harvests keep their logged order by permanent ID`() = runTest {
        createV9Database { v9 ->
            FullV9Garden.forEach(v9::execSQL)
            v9.execSQL("INSERT INTO harvests VALUES (70000, 1, '2026-07-01', NULL)")
        }
        val db = upgrade()
        val planting = db.harvestDao().getById(1)!!.plantingId
        db.harvestDao().insert(HarvestEntity(plantingId = planting, date = LocalDate(2026, 7, 2)))
        db.close()

        val inOrder = rows("SELECT id FROM harvests ORDER BY uid").map { it.single()!!.toInt() }

        assertEquals(inOrder.sorted(), inOrder)
    }

    @Test
    fun `a new bed doesn't reuse a deleted bed's number`() = runTest {
        createV9Database { v9 -> FullV9Garden.forEach(v9::execSQL) }
        val db = upgrade()
        val gardenId = db.gardenDao().getActive().single().id

        val id = db.bedDao().insert(
            BedEntity(
                name = "New",
                rowCount = 1,
                columnCount = 1,
                yardX = 30,
                yardY = 0,
                quarterTurns = 0,
                gardenId = gardenId,
            ),
        )

        assertEquals(4, id)
        db.close()
    }

    @Test
    fun `an empty garden upgrades with no garden`() = runTest {
        createV9Database {}

        val db = upgrade()

        assertEquals(emptyList(), db.gardenDao().getActive())
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-9-10-test.db"

        // Gradle runs unit tests from the module directory.
        const val V9_SCHEMA = "schemas/com.gardeningapp.data.GardenDatabase/9.json"
        val UidTables = listOf(
            "gardens",
            "beds",
            "crops",
            "plantings",
            "seed_packets",
            "reminders",
            "saved_reminders",
            "harvests",
        )

        // Harvests' are version 7, which sort by age, and the rest are version 4.
        val RANDOM_UUID = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[47][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")
    }
}
