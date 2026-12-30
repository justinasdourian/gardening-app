package com.gardeningapp.data.online

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.InMemoryPreferences
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The tables saved online, with their columns. A new one must be saved in a record, or listed as this phone's own. */
private val SavedColumns = mapOf(
    "gardens" to "id name zipCode zone createdDate removedDate uid",
    "beds" to "id name rowCount columnCount yardX yardY quarterTurns archivedDate gardenId uid",
    "crops" to "id name normalizedName sowing uid",
    // amountPromptedOn is this phone's own.
    "seed_packets" to "id cropId variety year amount seedCount source notes amountPromptedOn daysToMaturityMin " +
        "daysToMaturityMax daysToEmergeMin daysToEmergeMax plantingDepth spacing uid",
    "saved_reminders" to "id title days everyDays uid",
    "plantings" to "id bedId areaLeft areaTop areaWidth areaHeight cropId variety sowing plantCount plantedDate " +
        "removedDate notes isCanceled clearedBedName seedPacketId isPlanned harvestStartedDate isNotifying " +
        "suggestedZone uid",
    "reminders" to "id plantingId type title savedReminderId dueDate isFixedDate everyDays untilDate startingDays " +
        "source daysBefore firstDoneDate lastDoneDate isFinished isDismissed isReminding isKept uid",
    "usual_reminders" to "type isOn days everyDays",
    "harvests" to "id plantingId date details uid",
)

private val OtherTables = setOf("timing_suggestions", "online_collections", "saved_records", "kept_links")

/** A garden using every saved column, with rows numbered in the order a restore adds them. */
private val EveryField = listOf(
    "INSERT INTO gardens VALUES (1, 'Home', '37206', '7b', '2026-04-01', NULL, 'g1')",
    "INSERT INTO gardens VALUES (2, 'Old', NULL, NULL, '2026-04-02', '2026-06-01', 'g2')",
    "INSERT INTO beds VALUES (1, 'Herbs', 8, 4, -3, 2, 1, NULL, 1, 'b1')",
    "INSERT INTO beds VALUES (2, 'Gone', 3, 3, 0, 0, 0, '2026-06-01', 2, 'b2')",
    "INSERT INTO crops VALUES (1, 'Tomato', 'tomato', 'PLANTED', 'c1')",
    "INSERT INTO seed_packets VALUES (1, 1, 'Cherokee', 2025, 'SOME', 40, 'Seed Co', 'From Ann 🌱', NULL, " +
        "70, 80, 5, 10, '1/4 in', '24 in', 'p1')",
    "INSERT INTO saved_reminders VALUES (1, 'Water', 3, 4, 's1')",
    "INSERT INTO plantings VALUES (1, 1, 0, 0, 96, 96, 1, 'Cherokee', 'PLANTED', 2, '2026-05-02', NULL, " +
        "'one' || char(10) || 'two', 0, NULL, 1, 0, '2026-07-20', 0, '7b', 'pl1')",
    "INSERT INTO plantings VALUES (2, 2, 0, 0, 96, 96, 1, NULL, 'SOWN', NULL, '2026-05-02', '2026-05-02', " +
        "NULL, 1, 'Gone', NULL, 1, NULL, 1, NULL, 'pl2')",
    "INSERT INTO reminders VALUES (1, 1, 'CUSTOM', 'Water', 1, '2026-05-05', 1, 4, '2026-09-01', 3, 'HER', 2, " +
        "'2026-05-05', '2026-05-09', 1, 1, 0, 1, 'r1')",
    "INSERT INTO usual_reminders VALUES ('THIN', 0, 21, 7)",
    "INSERT INTO harvests VALUES (1, 1, '2026-07-22', '3 big ones', '00000000-0001-7000-8000-000000000001')",
    "INSERT INTO harvests VALUES (2, 1, '2026-07-21', NULL, '00000000-0002-7000-8000-000000000002')",
)

@RunWith(RobolectricTestRunner::class)
class RecordStoreTest : DatabaseTestBase() {
    private lateinit var store: RecordStore
    private lateinit var emptyDb: GardenDatabase
    private val emptyPreferences = InMemoryPreferences()

    @Before
    fun createStores() {
        store = RecordStore(db, preferences)
        emptyDb = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), GardenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeEmptyDatabase() {
        emptyDb.close()
    }

    private fun GardenDatabase.run(statements: List<String>) = statements.forEach(openHelper.writableDatabase::execSQL)

    private fun GardenDatabase.rows(sql: String): List<List<String?>> =
        openHelper.writableDatabase.query(sql).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(List(cursor.columnCount) { cursor.getString(it) })
            }
        }

    private fun GardenDatabase.everything() = SavedColumns.keys.associateWith { rows("SELECT * FROM $it ORDER BY 1") }

    private suspend fun read() = store.read("seeds", "settings").records

    /** Writes [records] in place of what [store] holds now. */
    private suspend fun RecordStore.put(records: List<OnlineRecord>) = write(records, read("seeds", "settings"))

    @Test
    fun `a garden using every field comes back to an empty phone with nothing lost`() = runTest {
        db.run(EveryField)
        preferences.edit {
            it[booleanPreferencesKey("notifications_on")] = false
            it[longPreferencesKey("harvest_basket_seed")] = 42
        }
        val restored = RecordStore(emptyDb, emptyPreferences)

        restored.put(read())

        assertEquals(db.everything(), emptyDb.everything())
        assertEquals(read(), restored.read("seeds", "settings").records)
        val saved = emptyPreferences.data.first()
        assertEquals(false, saved[booleanPreferencesKey("notifications_on")])
        assertEquals(42, saved[longPreferencesKey("harvest_basket_seed")])
    }

    @Test
    fun `every column of the database is accounted for`() {
        val tables = db.rows("SELECT name FROM sqlite_master WHERE type = 'table'")
            .map { it.single()!! }
            .filterNot { it.startsWith("sqlite") || it == "android_metadata" || it == "room_master_table" }

        assertEquals(SavedColumns.keys + OtherTables, tables.toSet())
        for ((table, columns) in SavedColumns) {
            val actual = db.rows("SELECT name FROM pragma_table_info('$table')").map { it.single() }
            assertEquals(columns.split(" ").toSet(), actual.toSet(), table)
        }
    }

    @Test
    fun `writing what is already there changes nothing, and new rows get new numbers`() = runTest {
        db.run(EveryField)
        val before = db.everything()
        val records = read()

        store.put(records)
        assertEquals(before, db.everything())

        store.put(records.filterNot { it.id == "r1" })
        store.put(records)
        assertEquals(listOf(listOf<String?>("2", "r1")), db.rows("SELECT id, uid FROM reminders"))
    }

    @Test
    fun `a newer format leaves the phone unchanged`() = runTest {
        db.run(EveryField)
        val before = db.everything()
        val records = read().map {
            if (it.id ==
                "b1"
            ) {
                it.copy(contents = JsonObject(it.contents + ("shape" to JsonPrimitive("Circle"))))
            } else {
                it
            }
        }

        assertFailsWith<NewerFormatException> { store.put(records.filterNot { it.id == "pl1" }) }

        assertEquals(before, db.everything())
    }

    @Test
    fun `a failure partway leaves the phone unchanged`() = runTest {
        db.run(EveryField)
        val before = db.everything()

        assertFailsWith<IllegalArgumentException> { store.put(read().filterNot { it.id == "b1" }) }

        assertEquals(before, db.everything())
    }

    @Test
    fun `a link to something not on this phone is kept`() = runTest {
        db.run(EveryField)
        val without = read().filterNot { it.id == "p1" || it.id == "s1" }

        store.put(without)

        assertEquals(listOf(listOf<String?>(null)), db.rows("SELECT seedPacketId FROM plantings WHERE uid = 'pl1'"))
        assertEquals(without.toSet(), read().toSet())
    }

    @Test
    fun `a packet that arrives later is linked again`() = runTest {
        db.run(EveryField)
        val all = read()
        store.put(all.filterNot { it.id == "p1" })

        store.put(all)

        assertNotEquals(listOf(listOf<String?>(null)), db.rows("SELECT seedPacketId FROM plantings WHERE uid = 'pl1'"))
        assertEquals(emptyList(), db.rows("SELECT * FROM kept_links"))
    }

    @Test
    fun `something she changed since the phone was read is never written over`() = runTest {
        db.run(EveryField)
        val read = store.read("seeds", "settings")
        db.run(listOf("UPDATE plantings SET notes = 'typed since' WHERE uid = 'pl1'"))
        val before = db.everything()

        assertFailsWith<PhoneChangedException> { store.write(read.records.filterNot { it.id == "r1" }, read) }

        assertEquals(before, db.everything())
    }

    @Test
    fun `a setting she changed since the phone was read is never written over`() = runTest {
        val read = store.read("seeds", "settings")
        preferences.edit { it[booleanPreferencesKey("notifications_on")] = false }

        assertFailsWith<PhoneChangedException> { store.write(read.records, read) }
    }

    @Test
    fun `an empty phone has only its settings`() = runTest {
        assertEquals(listOf("settings"), read().map { it.id })
    }

    @Test
    fun `the server's sample garden is read with its own field names`() = runTest {
        val sample = Json.parseToJsonElement(File("../server/test/sample-garden.json").readText()).jsonObject
        val records = sample.flatMap { (collection, list) ->
            list.jsonArray.map { it.jsonObject }.map {
                val id = it.getValue("id").jsonPrimitive.content
                val kind = it.getValue("kind").jsonPrimitive.content
                OnlineRecord(collection, id, kind, it.getValue("contents").jsonObject)
            }
        }

        store.put(records)
        val again = read().associateBy { it.id }

        for (record in records.filterNot { it.kind == "crop" }) {
            val written = again.getValue(record.id).contents
            assertEquals(record.contents, JsonObject(written.filterKeys { it in record.contents }), record.id)
        }
    }
}
