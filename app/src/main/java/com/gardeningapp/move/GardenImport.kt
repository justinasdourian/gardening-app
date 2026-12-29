package com.gardeningapp.move

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.util.Log
import androidx.core.net.toUri
import androidx.datastore.preferences.preferencesDataStoreFile
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.notifications.NotificationPermission
import com.gardeningapp.notifications.NotificationStore
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.flow.first

private const val TAG = "GardenImport"

/** How often a garden that keeps changing in the old app is copied before giving up until the next open. */
private const val ATTEMPTS = 3

/** What SQLite may leave beside a database. None of it belongs to the one being put in place. */
private val SidecarSuffixes = listOf("-wal", "-shm", "-journal")

/**
 * Brings the garden over from the old app, `com.gardeningapp`, the first time this one opens. A database in place
 * means there is nothing left to do. While [isNeeded], nothing may open the database, or the garden would never be
 * copied. See docs/decisions/move.md.
 */
class GardenImport(private val context: Context) {
    /** The old app. Debug builds pair with debug builds. */
    val oldPackage: String =
        if (context.packageName.endsWith(".dev")) "com.gardeningapp.dev" else "com.gardeningapp"

    private val database = context.getDatabasePath(GardenDatabase.NAME)
    private val folder = File(context.noBackupFilesDir, "incoming")
    private val oldGarden = "content://$oldPackage.move".toUri()

    /** True from the copy until the notification prompt has been decided, in the process that copied. */
    private var hasJustArrived = false

    /** True while this app has no garden and the old app, signed with the same key, is there to give one. */
    val isNeeded: Boolean
        get() = !database.exists() &&
            context.packageManager.checkSignatures(context.packageName, oldPackage) ==
            PackageManager.SIGNATURE_MATCH

    /**
     * Copies the garden if it [isNeeded]. Returns false if that failed: nothing is in place, the old app has the
     * garden back, and the next call tries again. Blocks, so call it off the main thread and leave that thread idle,
     * or Android may not close the old app's screen in time.
     */
    @Synchronized
    fun run(): Boolean {
        if (!isNeeded) return true
        val isCopied = try {
            (1..ATTEMPTS).any { copy() }
        } catch (e: Exception) {
            // Whatever went wrong, the answer is the same: leave the garden where it is.
            Log.w(TAG, "Couldn't copy the garden", e)
            false
        } finally {
            folder.deleteRecursively()
        }
        if (isCopied) hasJustArrived = true else giveBack()
        return isCopied
    }

    /**
     * Whether to show Android's notification prompt now, true at most once: the garden has just arrived, the old app
     * was allowed to notify with her switch on, and this app hasn't been answered. The permission can't move across.
     */
    suspend fun takeNotificationPrompt(store: NotificationStore): Boolean {
        if (!hasJustArrived) return false
        val isOwed = store.isOn.first() && !store.hasAsked.first() && NotificationPermission.canAsk(context) &&
            context.packageManager.checkPermission(Manifest.permission.POST_NOTIFICATIONS, oldPackage) ==
            PackageManager.PERMISSION_GRANTED
        hasJustArrived = false
        return isOwed
    }

    /** Opens the old app, where the garden still is. */
    fun openOldApp() {
        context.packageManager.getLaunchIntentForPackage(oldPackage)?.let(context::startActivity)
    }

    /** One copy. Returns false if the garden changed in the old app before it could step aside. */
    private fun copy(): Boolean {
        folder.deleteRecursively()
        check(folder.mkdirs()) { "Can't make $folder" }
        val prepared = call(PREPARE)
        val fingerprint = requireNotNull(prepared.getString(DATABASE_SHA256)) { "No database fingerprint" }
        val garden = receive(DATABASE, fingerprint)
        val settings = receive(SETTINGS, requireNotNull(prepared.getString(SETTINGS_SHA256)) { "No settings" })
        check(garden, requireNotNull(prepared.getBundle(ROW_COUNTS)) { "No row counts" })

        val reply = call(DONE, fingerprint)
        check(reply.containsKey(MOVED)) { "The old app didn't say whether the garden moved" }
        if (!reply.getBoolean(MOVED)) return false

        put(settings, context.preferencesDataStoreFile(GardenApplication.PREFERENCES_NAME))
        // Last: a database in place means the garden has arrived.
        SidecarSuffixes.forEach { File(database.path + it).delete() }
        put(garden, database)
        return true
    }

    /** Asking for a copy takes the old app out of having stepped aside, so it doesn't send her straight back. */
    private fun giveBack() {
        try {
            call(PREPARE)
        } catch (e: Exception) {
            // An old app without the provider never stepped aside.
            Log.w(TAG, "Couldn't ask the old app to take the garden back", e)
        }
    }

    private fun call(method: String, argument: String? = null): Bundle =
        requireNotNull(context.contentResolver.call(oldGarden, method, argument, null)) { "No reply to $method" }

    private fun receive(name: String, fingerprint: String): File {
        val file = File(folder, name)
        val source = oldGarden.buildUpon().appendPath(name).build()
        requireNotNull(context.contentResolver.openInputStream(source)) { "Can't read $name" }.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
                // On disk before the old app steps aside.
                output.fd.sync()
            }
        }
        val sha256 = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
        check(sha256.joinToString("") { "%02x".format(it) } == fingerprint) { "$name arrived damaged" }
        return file
    }

    private fun check(garden: File, rowCounts: Bundle) {
        val flags = SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
        SQLiteDatabase.openDatabase(garden.path, null, flags).use { db ->
            check(db.singleValue("PRAGMA integrity_check") == "ok") { "The database is damaged" }
            for (table in rowCounts.keySet()) {
                val rows = db.singleValue("SELECT COUNT(*) FROM `$table`").toInt()
                check(rows == rowCounts.getInt(table)) { "$table has $rows rows" }
            }
        }
    }

    private fun SQLiteDatabase.singleValue(sql: String): String = rawQuery(sql, null).use {
        check(it.moveToFirst()) { "Nothing from $sql" }
        it.getString(0)
    }

    private fun put(file: File, target: File) {
        requireNotNull(target.parentFile).mkdirs()
        check(file.renameTo(target)) { "Can't put ${target.name} in place" }
    }

    /** What the old app's provider, `GardenMoveProvider` in its last release, takes and returns. */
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
