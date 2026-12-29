package com.gardeningapp

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStore
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.build
import com.gardeningapp.data.scan.MlKitPacketReader
import com.gardeningapp.data.scan.PacketReader
import com.gardeningapp.notifications.AndroidNotificationPermissions
import com.gardeningapp.notifications.ReminderNotifications
import com.gardeningapp.ui.scan.CameraScanning
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.appPreferences by preferencesDataStore(name = "heirloom")

/** Holds the app's single database and [AppContainer]. Manual DI is enough for an app this size. */
class GardenApplication : Application() {
    private val database: GardenDatabase by lazy { GardenDatabase.build(this) }

    /** For work that outlives a screen, such as a notification button. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val container: AppContainer by lazy {
        // Outside Auto Backup, so a restored phone starts fresh.
        val device = PreferenceDataStoreFactory.create { File(noBackupFilesDir, "notifications.preferences_pb") }
        AppContainer(database, appPreferences, device, AndroidNotificationPermissions(this), CameraScanning())
    }
    val packetReader: PacketReader by lazy { MlKitPacketReader() }

    val notifications: ReminderNotifications by lazy {
        ReminderNotifications(this, container.repository, container.reminders, container.notificationStore)
    }
}
