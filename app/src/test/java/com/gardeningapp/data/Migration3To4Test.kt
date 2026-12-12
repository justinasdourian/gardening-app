package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Builds a real v3 database from the committed v3 schema JSON and opens it as v4. Room's post-migration check fails
 * the open if the migrated tables differ from the v4 entities. See [MigrationTest] for why MigrationTestHelper
 * isn't used.
 */
@RunWith(RobolectricTestRunner::class)
class Migration3To4Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createV3Database(populate: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { v3 ->
            for (sql in schemaStatements()) v3.execSQL(sql)
            populate(v3)
            v3.version = 3
        }
    }

    private fun schemaStatements(): List<String> {
        val entities = JSONObject(File(V3_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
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

    private fun openAsV4(): GardenDatabase = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
        .addMigrations(*GardenDatabase.MIGRATIONS)
        .allowMainThreadQueries()
        .build()

    private fun createGardenWithPlantings(v3: SQLiteDatabase) {
        v3.execSQL("INSERT INTO beds VALUES (1, 'Herbs', 4, 4, 0, 0, 0, NULL)")
        v3.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale')")
        v3.execSQL(
            "INSERT INTO plantings (id, bedId, rowIndex, columnIndex, cropId, variety, plantCount, plantedDate, " +
                "removedDate, activeMarker, notes, isCanceled, clearedBedName) VALUES " +
                "(1, 1, 0, 0, 1, 'Lacinato', 3, '2026-04-01', NULL, 1, 'Slow start', 0, NULL), " +
                "(2, 1, 1, 0, 1, NULL, 1, '2026-03-01', '2026-05-01', NULL, NULL, 0, 'Herbs')",
        )
    }

    @Test
    fun `migrating keeps every planting column and leaves the packet link empty`() = runTest {
        createV3Database(::createGardenWithPlantings)
        val db = openAsV4()

        val active = checkNotNull(db.plantingDao().getById(1))
        val cleared = checkNotNull(db.plantingDao().getById(2))

        assertEquals("Lacinato", active.variety)
        assertEquals(3, active.plantCount)
        assertEquals("Slow start", active.notes)
        assertEquals(LocalDate.of(2026, 5, 1), cleared.removedDate)
        assertEquals("Herbs", cleared.clearedBedName)
        assertNull(active.seedPacketId)
        assertNull(cleared.seedPacketId)
        assertEquals(0, db.seedPacketDao().observeAll().first().size)
        db.close()
    }

    @Test
    fun `after migrating the packet link is a foreign key and a packet can be added and linked`() = runTest {
        createV3Database(::createGardenWithPlantings)
        val db = openAsV4()
        val seeds = SeedRepository(db, CropRepository(db.cropDao(), db.plantingDao()))

        assertFailsWith<SQLiteConstraintException> {
            db.plantingDao().update(checkNotNull(db.plantingDao().getById(1)).copy(seedPacketId = 99))
        }
        val packet = seeds.addPacket(PacketDraft("Kale", null, null, SeedAmount.Full, null, null, null))
        db.plantingDao().update(checkNotNull(db.plantingDao().getById(1)).copy(seedPacketId = packet))

        assertEquals(packet, db.plantingDao().getById(1)?.seedPacketId)
        assertFailsWith<SQLiteConstraintException> {
            db.openHelper.writableDatabase.execSQL("DELETE FROM seed_packets")
        }
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-3-4-test.db"

        // Gradle runs unit tests from the module directory.
        const val V3_SCHEMA = "schemas/com.gardeningapp.data.GardenDatabase/3.json"
    }
}
