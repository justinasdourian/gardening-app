package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Builds a real v4 database from the committed v4 schema JSON and opens it as v5, as [Migration3To4Test] does. */
@RunWith(RobolectricTestRunner::class)
class Migration4To5Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createV4Database(populate: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { v4 ->
            for (sql in schemaStatements()) v4.execSQL(sql)
            populate(v4)
            v4.version = 4
        }
    }

    private fun schemaStatements(): List<String> {
        val entities = JSONObject(File(V4_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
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

    private fun openAsV5(): GardenDatabase = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
        .addMigrations(*GardenDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    @Test
    fun `migrating keeps every packet and leaves its growing info empty`() = runTest {
        createV4Database { v4 ->
            v4.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale')")
            v4.execSQL(
                "INSERT INTO seed_packets (id, cropId, variety, year, amount, seedCount, source, notes) " +
                    "VALUES (1, 1, 'Lacinato', 2025, 'LOW', 30, 'Baker Creek', 'Slow start')",
            )
        }
        val db = openAsV5()

        val packet = SeedRepository(db, CropRepository(db)).observePackets().first().single()

        assertEquals("Lacinato", packet.variety)
        assertEquals(2025, packet.year)
        assertEquals(SeedAmount.Low, packet.amount)
        assertEquals(30, packet.seedCount)
        assertEquals("Baker Creek", packet.source)
        assertEquals("Slow start", packet.notes)
        assertEquals(GrowingInfo(), packet.growing)
        assertNull(db.seedPacketDao().getById(1)?.daysToMaturityMin)
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-4-5-test.db"

        // Gradle runs unit tests from the module directory.
        const val V4_SCHEMA = "schemas/com.gardeningapp.data.GardenDatabase/4.json"
    }
}
