package com.gardeningapp.move

import android.app.Application
import android.content.ComponentName
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import java.io.File
import java.security.MessageDigest
import org.robolectric.Shadows.shadowOf

const val OLD_APP = "com.gardeningapp.dev"

private val ourKey = Signature("0a1b2c")

/** Installs the old app, signed with this app's key unless [key] says otherwise. */
fun Application.installOldApp(key: Signature = ourKey) {
    val packages = shadowOf(packageManager)
    @Suppress("DEPRECATION") // Robolectric compares the old signatures field.
    packages.getInternalMutablePackageInfo(packageName).signatures = arrayOf(ourKey)
    @Suppress("DEPRECATION") // Robolectric compares the old signatures field.
    packages.installPackage(
        PackageInfo().also {
            it.packageName = OLD_APP
            it.signatures = arrayOf(key)
        },
    )
    val activity = ComponentName(OLD_APP, "com.gardeningapp.MainActivity")
    packages.addActivityIfNotPresent(activity)
    packages.addIntentFilterForActivity(
        activity,
        IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
    )
}

/** Stands in for the old app's provider, with the same protocol and ways to go wrong. */
class FakeOldApp : ContentProvider() {
    /** The garden it hands over. */
    lateinit var garden: File
    var settings = ByteArray(0)
    val calls = mutableListOf<String>()

    /** What [GardenImport.DONE] replies, one each call. The last one repeats. */
    var doneReplies = listOf<() -> Bundle>({ reply(hasMoved = true) })
    var isDamagingFiles = false
    var extraRows = 0

    fun reply(hasMoved: Boolean) = Bundle().apply { putBoolean(GardenImport.MOVED, hasMoved) }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        calls += method
        if (method == GardenImport.DONE) {
            val done = calls.count { it == GardenImport.DONE }
            return doneReplies[(done - 1).coerceAtMost(doneReplies.lastIndex)]()
        }
        return Bundle().apply {
            putString(GardenImport.DATABASE_SHA256, sha256(garden.readBytes()))
            putString(GardenImport.SETTINGS_SHA256, sha256(settings))
            putBundle(GardenImport.ROW_COUNTS, rowCounts())
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val bytes = if (uri.lastPathSegment == GardenImport.DATABASE) garden.readBytes() else settings
        val sent = File(requireNotNull(context).cacheDir, "sent-${uri.lastPathSegment}")
        sent.writeBytes(if (isDamagingFiles) bytes + 1 else bytes)
        return ParcelFileDescriptor.open(sent, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private fun rowCounts(): Bundle {
        val db = SQLiteDatabase.openDatabase(garden.path, null, SQLiteDatabase.OPEN_READONLY)
        val tables = db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { cursor ->
            List(cursor.count) {
                cursor.moveToPosition(it)
                cursor.getString(0)
            }
        }
        return Bundle().apply {
            for (table in tables) {
                val rows = db.rawQuery("SELECT * FROM `$table`", null).use { it.count }
                putInt(table, rows + extraRows)
            }
        }.also { db.close() }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    override fun onCreate(): Boolean = true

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
}
