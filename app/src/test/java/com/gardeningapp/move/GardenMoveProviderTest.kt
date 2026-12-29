package com.gardeningapp.move

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.pm.Signature
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.GardenApplication
import com.gardeningapp.MainActivity
import com.gardeningapp.data.fillEveryColumn
import com.gardeningapp.notifications.ReminderAlarms
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest
import java.time.Instant
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class GardenMoveProviderTest {
    private val app = ApplicationProvider.getApplicationContext<GardenApplication>()
    private val provider = Robolectric.buildContentProvider(GardenMoveProvider::class.java)
        .create("${app.packageName}.move")
        .get()
    private val alarms = shadowOf(app.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
    private val notifications = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    // Written by hand: the app's DataStore outlives a test, so it may not write to this test's folder.
    private val settings = app.preferencesDataStoreFile(GardenApplication.PREFERENCES_NAME)

    // A saved "has_seen_welcome", in DataStore's own format, so a later test that reads it can.
    private val settingsBytes =
        byteArrayOf(10, 22, 10, 16) + "has_seen_welcome".toByteArray() + byteArrayOf(18, 2, 8, 1)

    @Before
    fun fillGarden() {
        app.installNewApp()
        callFrom(NEW_APP)
        app.database.fillEveryColumn()
        requireNotNull(settings.parentFile).mkdirs()
        settings.writeBytes(settingsBytes)
    }

    @After
    fun finishBackgroundWork() {
        // Taking the garden back starts a sync, which has to end before the next test.
        runBlocking { requireNotNull(app.scope.coroutineContext[Job]).children.forEach { it.join() } }
        settings.delete()
    }

    @Test
    fun `the renamed app gets the garden and settings with matching fingerprints`() {
        val reply = provider.call(GardenMoveProvider.PREPARE, null, null)

        val database = read(GardenMoveProvider.DATABASE)
        val copiedSettings = read(GardenMoveProvider.SETTINGS)
        assertEquals(sha256(database), reply.getString(GardenMoveProvider.DATABASE_SHA256))
        assertEquals(sha256(copiedSettings), reply.getString(GardenMoveProvider.SETTINGS_SHA256))
        assertContentEquals(settingsBytes, copiedSettings)
        val rowCounts = requireNotNull(reply.getBundle(GardenMoveProvider.ROW_COUNTS))
        assertEquals(1, rowCounts.getInt("plantings"))
        assertEquals(1, countPlantings(database))
    }

    @Test
    fun `settings never saved arrive as an empty file`() {
        settings.delete()

        provider.call(GardenMoveProvider.PREPARE, null, null)

        assertEquals(0, read(GardenMoveProvider.SETTINGS).size)
    }

    @Test
    fun `an app with another name or key is refused`() {
        for (caller in listOf("com.example.other", null)) {
            callFrom(caller)
            assertRefused()
        }
        app.uninstallNewApp()
        app.installNewApp(key = Signature("ff"))
        callFrom(NEW_APP)
        assertRefused()
    }

    @Test
    fun `only the two copied files can be read, and only read`() {
        provider.call(GardenMoveProvider.PREPARE, null, null)

        assertFailsWith<FileNotFoundException> { provider.openFile(uri("../databases/garden.db-wal"), "r") }
        assertFailsWith<IllegalArgumentException> { provider.openFile(uri(GardenMoveProvider.DATABASE), "rw") }
    }

    @Test
    fun `done stops reminders and opens the renamed app from the icon`() {
        ReminderAlarms(app).set(Instant.now().plusSeconds(3600))
        notifications.notify(1, Notification())
        provider.call(GardenMoveProvider.PREPARE, null, null)

        provider.call(GardenMoveProvider.DONE, null, null)

        assertNull(alarms.peekNextScheduledAlarm())
        assertEquals(0, shadowOf(notifications).size())
        val activity = Robolectric.buildActivity(MainActivity::class.java).create().get()
        assertTrue(activity.isFinishing)
        assertEquals(NEW_APP, shadowOf(activity).nextStartedActivity.component?.packageName)
    }

    @Test
    fun `uninstalling the renamed app gives the garden back`() {
        provider.call(GardenMoveProvider.PREPARE, null, null)
        provider.call(GardenMoveProvider.DONE, null, null)

        app.uninstallNewApp()

        assertFalse(app.move.isSteppedAside)
        assertFalse(app.move.openNewApp())
    }

    @Test
    fun `asking for the garden again takes it back until the next done`() {
        provider.call(GardenMoveProvider.PREPARE, null, null)
        provider.call(GardenMoveProvider.DONE, null, null)

        provider.call(GardenMoveProvider.PREPARE, null, null)

        assertFalse(app.move.isSteppedAside)
    }

    @Test
    fun `an interrupted copy is replaced on the next try`() {
        val folder = File(app.noBackupFilesDir, "move").apply { mkdirs() }
        File(folder, GardenMoveProvider.DATABASE).writeText("half a garden")

        provider.call(GardenMoveProvider.PREPARE, null, null)

        assertEquals(1, countPlantings(read(GardenMoveProvider.DATABASE)))
        assertFalse(app.move.isSteppedAside)
    }

    private fun callFrom(packageName: String?) {
        shadowOf(provider).setCallingPackage(packageName)
    }

    private fun assertRefused() {
        for (method in listOf(GardenMoveProvider.PREPARE, GardenMoveProvider.DONE)) {
            assertFailsWith<SecurityException> { provider.call(method, null, null) }
        }
        assertFailsWith<SecurityException> { provider.openFile(uri(GardenMoveProvider.DATABASE), "r") }
    }

    private fun uri(name: String): Uri = Uri.parse("content://${app.packageName}.move").buildUpon()
        .appendPath(name)
        .build()

    private fun read(name: String): ByteArray =
        ParcelFileDescriptor.AutoCloseInputStream(provider.openFile(uri(name), "r")).use { it.readBytes() }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun countPlantings(database: ByteArray): Int {
        val file = File(app.cacheDir, "received.db").apply { writeBytes(database) }
        val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        return db.rawQuery("SELECT * FROM plantings", null).use { it.count }.also { db.close() }
    }
}
