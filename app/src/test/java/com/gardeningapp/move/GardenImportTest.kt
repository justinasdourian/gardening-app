package com.gardeningapp.move

import android.content.Intent
import android.content.pm.Signature
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.os.Looper
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.GardenApplication
import com.gardeningapp.MainActivity
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.fillEveryColumn
import com.gardeningapp.notifications.ReminderActionReceiver
import com.gardeningapp.notifications.ReminderReceiver
import java.io.File
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class GardenImportTest {
    private val app = ApplicationProvider.getApplicationContext<GardenApplication>()
    private val database = app.getDatabasePath(GardenDatabase.NAME)
    private val settings = app.preferencesDataStoreFile(GardenApplication.PREFERENCES_NAME)

    // A saved "has_seen_welcome", in DataStore's own format.
    private val settingsBytes =
        byteArrayOf(10, 22, 10, 16) + "has_seen_welcome".toByteArray() + byteArrayOf(18, 2, 8, 1)

    @After
    fun removeSettings() {
        settings.delete()
    }

    @Test
    fun `every column of every table and the settings arrive identical`() {
        val old = oldApp(filled = true)

        assertTrue(app.gardenImport.run())

        assertEquals(dump(old.garden), dump(database))
        assertContentEquals(settingsBytes, settings.readBytes())
        assertEquals(listOf("prepare", "done"), old.calls)
        assertFalse(app.gardenImport.isNeeded)
        assertFalse(File(app.noBackupFilesDir, "incoming").exists())
    }

    @Test
    fun `the arrived database opens as the garden`() {
        oldApp(filled = true)

        app.gardenImport.run()

        val garden = Room.databaseBuilder(app, GardenDatabase::class.java, GardenDatabase.NAME).build()
        assertEquals(8, garden.openHelper.writableDatabase.version)
        garden.close()
    }

    @Test
    fun `an empty garden with no settings arrives empty`() {
        val old = oldApp(filled = false)
        old.settings = ByteArray(0)

        assertTrue(app.gardenImport.run())

        assertEquals(dump(old.garden), dump(database))
        assertEquals(0, settings.readBytes().size)
    }

    @Test
    fun `an app that has a garden is left alone and never asks again`() {
        val old = oldApp(filled = true)
        database.parentFile?.mkdirs()
        database.writeText("her garden, even an emptied one")

        assertTrue(app.gardenImport.run())

        assertEquals("her garden, even an emptied one", database.readText())
        assertTrue(old.calls.isEmpty())
    }

    @Test
    fun `without the old app there is nothing to copy`() {
        assertFalse(app.gardenImport.isNeeded)
        assertTrue(app.gardenImport.run())

        assertFalse(database.exists())
    }

    @Test
    fun `an app with the old name but another key is ignored`() {
        app.installOldApp(key = Signature("ff"))

        assertFalse(app.gardenImport.isNeeded)
    }

    @Test
    fun `a garden that changed during the copy is copied again`() {
        val old = oldApp(filled = true)
        old.doneReplies = listOf({ old.reply(hasMoved = false) }, { old.reply(hasMoved = true) })

        assertTrue(app.gardenImport.run())

        assertEquals(listOf("prepare", "done", "prepare", "done"), old.calls)
        assertEquals(dump(old.garden), dump(database))
    }

    @Test
    fun `a garden that keeps changing is left for the next open`() {
        val old = oldApp(filled = true)
        old.doneReplies = listOf({ old.reply(hasMoved = false) })

        assertFailsAndGivesBack(old)
        assertEquals(3, old.calls.count { it == "done" })
    }

    @Test
    fun `a done that throws leaves nothing in place, then works next time`() {
        val old = oldApp(filled = true)
        old.doneReplies = listOf({ throw IllegalStateException("Can't hand over") }, { old.reply(hasMoved = true) })

        assertFailsAndGivesBack(old)
        assertTrue(app.gardenImport.run())

        assertEquals(dump(old.garden), dump(database))
    }

    @Test
    fun `a done that doesn't say moved is a failure`() {
        val old = oldApp(filled = true)
        old.doneReplies = listOf({ Bundle() })

        assertFailsAndGivesBack(old)
    }

    @Test
    fun `a file damaged on the way is refused before the old app steps aside`() {
        val old = oldApp(filled = true)
        old.isDamagingFiles = true

        assertFailsAndGivesBack(old)
        assertFalse("done" in old.calls)
    }

    @Test
    fun `a table with rows missing is refused before the old app steps aside`() {
        val old = oldApp(filled = true)
        old.extraRows = 1

        assertFailsAndGivesBack(old)
        assertFalse("done" in old.calls)
    }

    @Test
    fun `an old app without the provider keeps the garden`() {
        app.installOldApp()

        assertFalse(app.gardenImport.run())

        assertFalse(database.exists())
        assertTrue(app.gardenImport.isNeeded)
    }

    @Test
    fun `leftovers of an interrupted copy are replaced`() {
        val old = oldApp(filled = true)
        File(app.noBackupFilesDir, "incoming").apply { mkdirs() }.resolve("garden.db").writeText("half")
        database.parentFile?.mkdirs()
        File(database.path + "-wal").writeText("stale")

        assertTrue(app.gardenImport.run())

        assertFalse(File(database.path + "-wal").exists())
        assertEquals(dump(old.garden), dump(database))
    }

    @Test
    fun `a failed copy opens the old app and never an empty garden`() {
        val old = oldApp(filled = true)
        old.doneReplies = listOf({ throw IllegalStateException("Can't hand over") })

        val screen = Robolectric.buildActivity(MainActivity::class.java).setup()
        waitUntil { screen.get().isFinishing }

        assertEquals(OLD_APP, shadowOf(screen.get()).nextStartedActivity.component?.packageName)
        assertFalse(database.exists())
        screen.pause().stop().destroy()
    }

    @Test
    fun `alarms, restarts and buttons leave the database alone until the garden arrives`() {
        app.installOldApp()

        ReminderReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        ReminderActionReceiver().onReceive(app, Intent(ReminderActionReceiver.ACTION_DONE))
        runBlocking { requireNotNull(app.scope.coroutineContext[Job]).children.forEach { it.join() } }

        assertFalse(database.exists())
    }

    private fun assertFailsAndGivesBack(old: FakeOldApp) {
        assertFalse(app.gardenImport.run())

        assertEquals("prepare", old.calls.last())
        assertFalse(database.exists())
        assertFalse(settings.exists())
    }

    /** Installs the old app and its provider, with a garden to hand over. */
    private fun oldApp(filled: Boolean): FakeOldApp {
        app.installOldApp()
        val old = Robolectric.buildContentProvider(FakeOldApp::class.java).create("$OLD_APP.move").get()
        val source = File(app.cacheDir, "old-garden.db")
        val garden = Room.databaseBuilder(app, GardenDatabase::class.java, source.path).build()
        if (filled) garden.fillEveryColumn()
        // One file with a rollback journal, as the old app hands it over.
        garden.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        garden.close()
        old.garden = source
        old.settings = settingsBytes
        return old
    }

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + WAIT_MILLIS
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
    }

    /** Every table's rows, each value with its type. */
    private fun dump(file: File): Map<String, List<List<String>>> {
        val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        fun rows(sql: String) = db.rawQuery(sql, null).use { cursor: Cursor ->
            List(cursor.count) { index ->
                cursor.moveToPosition(index)
                List(cursor.columnCount) {
                    if (cursor.isNull(it)) "null" else "${cursor.getType(it)}:${cursor.getString(it)}"
                }
            }
        }
        val tables = rows("SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name")
            .map { it.single().substringAfter(':') }
        return tables.associateWith { rows("SELECT * FROM `$it` ORDER BY rowid") }.also { db.close() }
    }

    private companion object {
        const val WAIT_MILLIS = 10_000L
    }
}
