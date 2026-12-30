package com.gardeningapp.move

import android.Manifest
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.os.Looper
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.GardenApplication
import com.gardeningapp.MainActivity
import com.gardeningapp.data.FullV8Garden
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.build
import com.gardeningapp.data.fillEveryColumn
import com.gardeningapp.notifications.NotificationStore
import com.gardeningapp.notifications.ReminderActionReceiver
import com.gardeningapp.notifications.ReminderReceiver
import java.io.File
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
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
        settings.deleteRecursively()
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
        assertEquals(10, garden.openHelper.writableDatabase.version)
        garden.close()
    }

    @Test
    fun `a version 8 garden, as the old app has it, arrives and opens`() {
        val old = oldApp(filled = false)
        makeVersion8(old.garden)

        assertTrue(app.gardenImport.run())

        assertEquals(dump(old.garden), dump(database))
        val garden = GardenDatabase.build(app)
        assertEquals(10, garden.openHelper.writableDatabase.version)
        garden.openHelper.writableDatabase.query("SELECT name FROM gardens").use {
            assertEquals(1, it.count)
        }
        garden.close()
        assertEquals(dump(old.garden).getValue("harvests"), dump(database).getValue("harvests").map { it.dropLast(1) })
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
    fun `a failure after the old app stepped aside takes the garden back, then works next time`() {
        val old = oldApp(filled = true)
        // A folder with something in it can't be renamed over, so putting the settings in place fails.
        File(settings, "in-the-way").apply { requireNotNull(parentFile).mkdirs() }.writeText("x")

        assertFalse(app.gardenImport.run())

        assertEquals(listOf("prepare", "done", "prepare"), old.calls)
        assertFalse(database.exists())

        settings.deleteRecursively()
        assertTrue(app.gardenImport.run())
        assertEquals(dump(old.garden), dump(database))
    }

    @Test
    fun `an arrived garden with reminders on asks to notify, once`() {
        oldApp(filled = true)
        allowOldAppToNotify()
        app.gardenImport.run()

        assertTrue(takeNotificationPrompt())
        assertFalse(takeNotificationPrompt())
    }

    @Test
    fun `no prompt with her reminders switch off`() {
        oldApp(filled = true)
        allowOldAppToNotify()
        app.gardenImport.run()

        assertFalse(takeNotificationPrompt { setOn(false) })
    }

    @Test
    fun `no prompt when the old app wasn't allowed to notify`() {
        oldApp(filled = true)
        app.gardenImport.run()

        assertFalse(takeNotificationPrompt())
    }

    @Test
    fun `no prompt when this app may already notify`() {
        oldApp(filled = true)
        allowOldAppToNotify()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        app.gardenImport.run()

        assertFalse(takeNotificationPrompt())
    }

    @Test
    fun `no prompt when she has already answered`() {
        oldApp(filled = true)
        allowOldAppToNotify()
        app.gardenImport.run()

        assertFalse(takeNotificationPrompt { markAsked() })
    }

    @Test
    fun `no prompt without a copy`() {
        app.installOldApp()
        allowOldAppToNotify()

        assertFalse(takeNotificationPrompt())
    }

    @Test
    fun `the first screen after the copy shows Android's prompt`() {
        oldApp(filled = true)
        allowOldAppToNotify()
        app.gardenImport.run()

        val screen = Robolectric.buildActivity(MainActivity::class.java).setup()
        waitUntil { shadowOf(screen.get()).lastRequestedPermission != null }

        val asked = shadowOf(screen.get()).lastRequestedPermission.requestedPermissions
        assertContentEquals(arrayOf(Manifest.permission.POST_NOTIFICATIONS), asked)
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

    private fun allowOldAppToNotify() {
        val old = shadowOf(app.packageManager).getInternalMutablePackageInfo(OLD_APP)
        old.requestedPermissions = arrayOf(Manifest.permission.POST_NOTIFICATIONS)
        old.requestedPermissionsFlags = intArrayOf(PackageInfo.REQUESTED_PERMISSION_GRANTED)
    }

    /** Asks with a notification store of the test's own, after [arrange] has set it up. */
    private fun takeNotificationPrompt(arrange: suspend NotificationStore.() -> Unit = {}): Boolean = runBlocking {
        val job = Job()
        val scope = CoroutineScope(Dispatchers.IO + job)
        val file = File(app.cacheDir, "prompt-${System.nanoTime()}.preferences_pb")
        val preferences = PreferenceDataStoreFactory.create(scope = scope) { file }
        val store = NotificationStore(preferences, preferences)
        store.arrange()
        app.gardenImport.takeNotificationPrompt(store).also { job.cancel() }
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

    /** Replaces [file] with the garden the old app has: version 8's tables, with something in each. */
    private fun makeVersion8(file: File) {
        SQLiteDatabase.deleteDatabase(file)
        val schema = JSONObject(File(V8_SCHEMA).readText()).getJSONObject("database").getJSONArray("entities")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            for (i in 0 until schema.length()) {
                val entity = schema.getJSONObject(i)
                val indices = entity.optJSONArray("indices")
                val statements =
                    listOf(entity) + List(indices?.length() ?: 0) { requireNotNull(indices).getJSONObject(it) }
                for (statement in statements) {
                    val sql = statement.getString("createSql")
                    db.execSQL(sql.replace("\${TABLE_NAME}", entity.getString("tableName")))
                }
            }
            FullV8Garden.forEach(db::execSQL)
            db.version = 8
        }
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

        // Gradle runs unit tests from the module directory.
        const val V8_SCHEMA = "../shared/schemas/com.gardeningapp.data.GardenDatabase/8.json"
    }
}
