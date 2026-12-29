package com.gardeningapp.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GardenCopyTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    // A real file with its write-ahead log, as on the phone.
    private val garden = GardenDatabase.build(context)
    private val target = File(context.cacheDir, "copy.db")

    @After
    fun closeDatabase() {
        garden.close()
    }

    @Test
    fun `every column of every table arrives identical`() {
        garden.fillEveryColumn()
        val live = dumpLive()

        val counts = garden.copyTo(target)

        assertEquals(live, dump(target))
        assertEquals(1, counts.getValue("harvests"))
        // A new table or column must be added to fillEveryColumn.
        for ((table, rows) in live) {
            assertTrue(rows.isNotEmpty(), "$table has no row")
            assertTrue(rows.flatten().none { it == "null" }, "$table has an empty column")
        }
    }

    @Test
    fun `an empty garden arrives empty`() {
        val live = dumpLive()

        val counts = garden.copyTo(target)

        assertEquals(live, dump(target))
        assertEquals(0, counts.getValue("beds"))
    }

    @Test
    fun `the copy is one file that opens as a garden`() {
        garden.fillEveryColumn()

        garden.copyTo(target)

        assertEquals(listOf(target.name), context.cacheDir.list().orEmpty().filter { it.startsWith(target.name) })
        val copy = Room.databaseBuilder(context, GardenDatabase::class.java, target.path).build()
        assertEquals(8, copy.openHelper.writableDatabase.version)
        copy.close()
    }

    @Test
    fun `new rows in the copy don't reuse a deleted row's id`() {
        garden.fillEveryColumn()
        garden.openHelper.writableDatabase.execSQL("INSERT INTO saved_reminders VALUES (9, 'Feed', 1, NULL)")
        garden.openHelper.writableDatabase.execSQL("DELETE FROM saved_reminders WHERE id = 9")

        garden.copyTo(target)

        val copy = SQLiteDatabase.openDatabase(target.path, null, SQLiteDatabase.OPEN_READWRITE)
        copy.execSQL("INSERT INTO saved_reminders (title, days) VALUES ('Mulch', 2)")
        val id = copy.rawQuery("SELECT id FROM saved_reminders WHERE title = 'Mulch'", null).use {
            it.moveToFirst()
            it.getLong(0)
        }
        copy.close()
        assertEquals(10, id)
    }

    @Test
    fun `a failed copy leaves the garden as it was, and the next one works`() {
        garden.fillEveryColumn()
        val live = dumpLive()

        assertFailsWith<RuntimeException> { garden.copyTo(File(context.cacheDir, "missing/copy.db")) }

        assertEquals(live, dumpLive())
        garden.copyTo(target)
        assertEquals(live, dump(target))
    }

    @Test
    fun `SQLite's own statistics don't stop the copy`() {
        garden.fillEveryColumn()
        garden.openHelper.writableDatabase.execSQL("ANALYZE")

        val counts = garden.copyTo(target)

        assertFalse("sqlite_stat1" in counts)
        assertEquals(1, counts.getValue("plantings"))
    }

    @Test
    fun `an unchanged garden matches its copy, and a changed one doesn't`() {
        garden.fillEveryColumn()
        garden.copyTo(target)
        var runs = 0

        assertTrue(garden.ifUnchangedSince(target) { runs++ })
        garden.openHelper.writableDatabase.execSQL("UPDATE harvests SET details = '4 big ones'")

        assertFalse(garden.ifUnchangedSince(target) { runs++ })
        assertEquals(1, runs)
    }

    private fun dumpLive() = dumpTables { garden.openHelper.writableDatabase.query(it) }

    private fun dump(file: File): Map<String, List<List<String>>> {
        val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        return dumpTables { db.rawQuery(it, null) }.also { db.close() }
    }

    /** Every table's rows, each value with its type. */
    private fun dumpTables(query: (String) -> Cursor): Map<String, List<List<String>>> {
        fun rows(sql: String) = query(sql).use { cursor ->
            List(cursor.count) { index ->
                cursor.moveToPosition(index)
                List(cursor.columnCount) {
                    if (cursor.isNull(it)) "null" else "${cursor.getType(it)}:${cursor.getString(it)}"
                }
            }
        }
        val tables = rows("SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name")
            .map { it.single().substringAfter(':') }
        return tables.associateWith { rows("SELECT * FROM `$it` ORDER BY rowid") }
    }
}
