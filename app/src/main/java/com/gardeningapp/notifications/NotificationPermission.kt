package com.gardeningapp.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** What the phone allows. Android 13 and up asks her; older versions allow notifications from the start. */
object NotificationPermission {
    /** Whether there is a permission to ask for and it isn't granted. */
    fun canAsk(context: Context): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

    /** Whether the phone's settings stop the app's reminders, whatever her switch in the app says. */
    fun isBlocked(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        val channel = manager.getNotificationChannelCompat(ReminderNotifier.CHANNEL)
        return !manager.areNotificationsEnabled() || channel?.importance == NotificationManagerCompat.IMPORTANCE_NONE
    }

    /** The app's page in the phone's notification settings. */
    fun settingsIntent(context: Context): Intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
}
