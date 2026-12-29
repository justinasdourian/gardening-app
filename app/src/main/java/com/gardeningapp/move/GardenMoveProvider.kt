package com.gardeningapp.move

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.datastore.preferences.preferencesDataStoreFile
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.copyTo
import com.gardeningapp.data.ifUnchangedSince
import java.io.File
import java.io.FileNotFoundException
import java.security.MessageDigest
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Hands the garden to the renamed app, and to no one else. It calls [PREPARE], reads [DATABASE] and [SETTINGS] from
 * `content://<package>.move/` and checks them against what [PREPARE] returned. Then it calls [DONE] with the database's
 * fingerprint, and puts the files in place only if the reply's [MOVED] is true. False means the garden changed since
 * the copy, so it starts again. A call that throws or returns no [MOVED] failed.
 */
class GardenMoveProvider : ContentProvider() {
    private val app: GardenApplication get() = requireNotNull(context).applicationContext as GardenApplication
    private val folder: File get() = File(app.noBackupFilesDir, "move")

    override fun onCreate(): Boolean = true

    @Synchronized
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        checkCaller()
        return when (method) {
            PREPARE -> reportingFailure { prepare() }
            DONE -> reportingFailure { done(requireNotNull(arg) { "No fingerprint" }) }
            else -> throw IllegalArgumentException("Unknown method $method")
        }
    }

    /**
     * Android passes only a few exception types to the caller, and an [java.io.IOException] would reach it as a
     * null reply with no error.
     */
    private fun reportingFailure(block: () -> Bundle): Bundle = try {
        block()
    } catch (e: Exception) {
        folder.deleteRecursively()
        throw IllegalStateException("Can't hand over the garden: $e", e)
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
        // So an open draft is saved before the copy, and nothing is typed into the old app after it.
        app.screens.closeAll()
        folder.deleteRecursively()
        check(folder.mkdirs()) { "Can't make $folder" }
        val database = File(folder, DATABASE)
        val rowCounts = app.database.copyTo(database)
        val settings = File(folder, SETTINGS).apply { writeBytes(liveSettings()) }
        return Bundle().apply {
            putString(DATABASE_SHA256, database.sha256())
            putString(SETTINGS_SHA256, settings.sha256())
            putBundle(ROW_COUNTS, Bundle().apply { rowCounts.forEach { (table, rows) -> putInt(table, rows) } })
        }
    }

    /** Steps aside, unless something was saved since the copy that [fingerprint] names. */
    private fun done(fingerprint: String): Bundle {
        val database = File(folder, DATABASE)
        check(database.sha256() == fingerprint) { "That isn't the latest copy" }
        app.screens.closeAll()
        val hasMoved = try {
            runBlocking { app.notifications.stepAside { markMovedIfUnchanged(database) } }
        } catch (e: Exception) {
            app.move.markNotMoved()
            throw e
        }
        folder.deleteRecursively()
        return Bundle().apply { putBoolean(MOVED, hasMoved) }
    }

    private fun markMovedIfUnchanged(database: File): Boolean {
        if (!File(folder, SETTINGS).readBytes().contentEquals(liveSettings())) return false
        return app.database.ifUnchangedSince(database) { app.move.markMoved() }
    }

    /** Settings that were never saved have no file, and an empty one reads as none. */
    private fun liveSettings(): ByteArray {
        val file = app.preferencesDataStoreFile(GardenApplication.PREFERENCES_NAME)
        return if (file.exists()) file.readBytes() else ByteArray(0)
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
        const val MOVED = "moved"
    }
}
