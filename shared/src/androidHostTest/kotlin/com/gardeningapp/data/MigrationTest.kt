package com.gardeningapp.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Builds a real v1 database from the committed v1 schema JSON, then opens it as v2. Room's own post-migration
 * check fails the open if the migrated tables differ from the v2 entities. Room's MigrationTestHelper isn't
 * used because 2.8.5 can't create a database under Robolectric (its driver rejects the resolved file path).
 */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun createV1Database(): File {
        val file = context.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { v1 ->
            for (sql in v1SchemaStatements()) v1.execSQL(sql)
            v1.execSQL("INSERT INTO beds (id, name, rowCount, columnCount) VALUES (1, 'Bed 1', 8, 4)")
            v1.execSQL("INSERT INTO crops (id, name, normalizedName) VALUES (1, 'Kale', 'kale')")
            v1.execSQL(
                "INSERT INTO plantings (bedId, rowIndex, columnIndex, cropId, variety, plantCount, plantedDate, " +
                    "removedDate, activeMarker) VALUES (1, 0, 0, 1, NULL, 1, '2026-04-15', NULL, 1)",
            )
            v1.version = 1
        }
        return file
    }

    private fun v1SchemaStatements(): List<String> {
        val entities = JSONObject(File(V1_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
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

    @Test
    fun `a v1 database with a bed, crop and planting opens as an empty v2 yard`() = runTest {
        createV1Database()
        val db = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
            .addMigrations(*GardenDatabase.MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        val preferences = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(context.cacheDir, "m.preferences_pb")
        }
        val repo = GardenRepository(db, preferences)

        assertTrue(repo.observeYard().first().isEmpty())
        assertTrue(repo.observeYardPlantings().first().isEmpty())
        assertEquals(emptyList(), repo.crops.allCrops())
        repo.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
        assertEquals(1, repo.observeYard().first().size)
        db.close()
    }

    @Test
    fun `a garden migrated from v1 copies whole`() = runTest {
        createV1Database()
        val db = Room.databaseBuilder(context, GardenDatabase::class.java, DB_NAME)
            .addMigrations(*GardenDatabase.MIGRATIONS)
            .build()
        db.fillEveryColumn()
        val target = File(context.cacheDir, "migrated-copy.db")

        val counts = db.copyTo(target)

        assertEquals(1, counts.getValue("plantings"))
        assertTrue(db.ifUnchangedSince(target) {})
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-test.db"

        // Gradle runs unit tests from the module directory.
        const val V1_SCHEMA = "schemas/com.gardeningapp.data.GardenDatabase/1.json"
    }
}
