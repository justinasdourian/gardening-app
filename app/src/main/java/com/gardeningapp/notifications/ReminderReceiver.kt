package com.gardeningapp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gardeningapp.GardenApplication

/**
 * The alarm ringing, and the system events that drop or move alarms: a restart, an app update and a clock or time
 * zone change.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as GardenApplication
        // Nothing to remind about until the garden arrives, and looking would open the database.
        if (app.gardenImport.isNeeded) return
        when (intent.action) {
            ACTION_RING -> finishLater(app.scope) { app.notifications.run() }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> finishLater(app.scope) { app.notifications.sync() }
        }
    }

    companion object {
        const val ACTION_RING = "com.gardeningapp.action.RING"
    }
}
