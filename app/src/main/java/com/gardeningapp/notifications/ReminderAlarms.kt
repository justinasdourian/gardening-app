package com.gardeningapp.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.getSystemService
import java.time.Instant

/** The one alarm that wakes the app to notify. Android delivers it within an hour, later in battery saver. */
class ReminderAlarms(private val context: Context) {
    private val manager = requireNotNull(context.getSystemService<AlarmManager>()) { "No alarm service" }

    /** Replaces whatever alarm is set. */
    fun set(time: Instant) {
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time.toEpochMilli(), ring())
    }

    fun cancel() {
        manager.cancel(ring())
    }

    private fun ring(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_RING),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
