package com.gardeningapp.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.gardeningapp.GardenApplication
import kotlinx.datetime.LocalDate

/** The buttons that work without opening the app: Mark done, Mark planted, Start harvest and Undo. */
class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as GardenApplication
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, 0)
        when (intent.action) {
            ACTION_DONE -> {
                val due = intent.getStringExtra(EXTRA_DUE)?.let(LocalDate::parse) ?: return
                finishLater(app.scope) { app.notifications.markDone(reminderId, due) }
                app.saveLaterIfSignedIn()
            }

            ACTION_UNDO -> {
                val undo = intent.getBundleExtra(EXTRA_UNDO) ?: return
                finishLater(app.scope) { app.notifications.undo(reminderId, undo) }
                app.saveLaterIfSignedIn()
            }
        }
    }

    companion object {
        const val ACTION_DONE = "com.gardeningapp.action.DONE"
        const val ACTION_UNDO = "com.gardeningapp.action.UNDO"
        const val EXTRA_REMINDER_ID = "reminderId"
        const val EXTRA_UNDO = "undo"
        const val EXTRA_DUE = "due"
    }
}
