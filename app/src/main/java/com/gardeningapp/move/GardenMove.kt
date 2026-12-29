package com.gardeningapp.move

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.io.File

/**
 * Where the garden lives. Once the renamed app has copied it, this app steps aside for as long as that one is
 * installed. See docs/decisions/move.md.
 */
class GardenMove(private val context: Context) {
    /** The renamed app. Debug builds pair with debug builds. */
    val newPackage: String =
        if (context.packageName.endsWith(".dev")) "com.garden_planner.dev" else "com.garden_planner"

    // Outside Auto Backup, so a restored phone never starts out stepped aside.
    private val marker = File(context.noBackupFilesDir, "moved")

    /** True when [packageName] is the renamed app, signed with the same key as this one. */
    fun isNewApp(packageName: String?): Boolean = packageName == newPackage &&
        context.packageManager.checkSignatures(context.packageName, newPackage) == PackageManager.SIGNATURE_MATCH

    val isSteppedAside: Boolean get() = newAppIntent() != null

    /** Opens the renamed app and returns true, if the garden lives there now. */
    fun openNewApp(): Boolean {
        val intent = newAppIntent() ?: return false
        context.startActivity(intent)
        return true
    }

    /** @throws java.io.IOException if the move can't be saved. */
    fun markMoved() {
        marker.writeBytes(ByteArray(0))
    }

    /** Takes the garden back. Returns true if it had moved. */
    fun markNotMoved(): Boolean = marker.delete()

    private fun newAppIntent(): Intent? {
        if (!marker.isFile || !isNewApp(newPackage)) return null
        return context.packageManager.getLaunchIntentForPackage(newPackage)
    }
}
