package com.gardeningapp.move

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.preferences.preferencesDataStoreFile
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.copyTo
import com.gardeningapp.notifications.ReminderAlarms
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest
import kotlinx.coroutines.launch

/**
 * Hands the garden to the renamed app, and to no one else. It calls [PREPARE], reads [DATABASE] and [SETTINGS] from
 * `content://<package>.move/`, checks them against what [PREPARE] returned, and calls [DONE] once they are in place.
 */
class GardenMoveProvider : ContentProvider() {
    private val app: GardenApplication get() = requireNotNull(context).applicationContext as GardenApplication
    private val folder: File get() = File(app.noBackupFilesDir, "move")

    override fun onCreate(): Boolean = true

    @Synchronized
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        checkCaller()
        return when (method) {
            PREPARE -> prepare()
            DONE -> done()
            else -> throw IllegalArgumentException("Unknown method $method")
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        checkCaller()
        require(mode == "r") { "The garden is read-only, not $mode" }
        val name = uri.lastPathSegment
        if (name != DATABASE && name != SETTINGS) throw FileNotFoundException("No file $name")
        return ParcelFileDescriptor.open(File(folder, name), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private fun checkCaller() {
        if (!app.move.isNewApp(callingPackage)) throw SecurityException("$callingPackage can't read the garden")
    }

    /** Writes a fresh copy. Asking for one means the renamed app has no garden, so this app takes it back. */
    private fun prepare(): Bundle {
        if (app.move.markNotMoved()) app.scope.launch { app.notifications.sync() }
        folder.deleteRecursively()
        check(folder.mkdirs()) { "Can't make $folder" }
        val database = File(folder, DATABASE)
        val rowCounts = try {
            app.database.copyTo(database)
        } catch (e: RuntimeException) {
            folder.deleteRecursively()
            // Only a few exception types reach the caller.
            throw IllegalStateException("Can't copy the garden", e)
        }
        val settings = File(folder, SETTINGS)
        val live = app.preferencesDataStoreFile(GardenApplication.PREFERENCES_NAME)
        // Settings that were never saved have no file, and an empty one reads as none.
        if (live.exists()) live.copyTo(settings) else settings.createNewFile()
        return Bundle().apply {
            putString(DATABASE_SHA256, database.sha256())
            putString(SETTINGS_SHA256, settings.sha256())
            putBundle(ROW_COUNTS, Bundle().apply { rowCounts.forEach { (table, rows) -> putInt(table, rows) } })
        }
    }

    private fun done(): Bundle {
        app.move.markMoved()
        ReminderAlarms(app).cancel()
        NotificationManagerCompat.from(app).cancelAll()
        folder.deleteRecursively()
        return Bundle()
    }

    private fun File.sha256(): String =
        MessageDigest.getInstance("SHA-256").digest(readBytes()).joinToString("") { "%02x".format(it) }

    override fun getType(uri: Uri): String? = null

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        0

    companion object {
        const val PREPARE = "prepare"
        const val DONE = "done"
        const val DATABASE = "garden.db"
        const val SETTINGS = "settings.preferences_pb"
        const val DATABASE_SHA256 = "databaseSha256"
        const val SETTINGS_SHA256 = "settingsSha256"
        const val ROW_COUNTS = "rowCounts"
    }
}
