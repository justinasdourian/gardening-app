package com.gardeningapp.move

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.Signature
import org.robolectric.Shadows.shadowOf

const val NEW_APP = "com.garden_planner.dev"

private val ourKey = Signature("0a1b2c")

/** Installs the renamed app, signed with this app's key unless [key] says otherwise. */
fun Application.installNewApp(key: Signature = ourKey) {
    val packages = shadowOf(packageManager)
    @Suppress("DEPRECATION") // Robolectric compares the old signatures field.
    packages.getInternalMutablePackageInfo(packageName).signatures = arrayOf(ourKey)
    @Suppress("DEPRECATION") // Robolectric compares the old signatures field.
    packages.installPackage(
        PackageInfo().also {
            it.packageName = NEW_APP
            it.signatures = arrayOf(key)
        },
    )
    val activity = ComponentName(NEW_APP, "$NEW_APP.MainActivity")
    packages.addActivityIfNotPresent(activity)
    packages.addIntentFilterForActivity(
        activity,
        IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
    )
}

fun Application.uninstallNewApp() {
    shadowOf(packageManager).removePackage(NEW_APP)
}
