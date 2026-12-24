package com.gardeningapp

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStore
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.build
import com.gardeningapp.data.scan.MlKitPacketReader
import com.gardeningapp.data.scan.PacketReader
import com.gardeningapp.notifications.NotificationStore
import com.gardeningapp.notifications.ReminderNotifications
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.appPreferences by preferencesDataStore(name = "heirloom")

/** Holds the app's single database and repositories. Manual DI is enough for one screen. */
class GardenApplication : Application() {
    private val database: GardenDatabase by lazy { GardenDatabase.build(this) }

    /** For work that outlives a screen, such as a notification button. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val repository: GardenRepository by lazy { GardenRepository(database, appPreferences) }
    val seeds: SeedRepository by lazy { SeedRepository(database, repository.crops) }
    val reminders: ReminderRepository by lazy { ReminderRepository(database) }
    val animationSettings: AnimationSettings by lazy { AnimationSettings(appPreferences) }
    val packetReader: PacketReader by lazy { MlKitPacketReader() }

    val notificationStore: NotificationStore by lazy {
        // Outside Auto Backup, so a restored phone starts fresh.
        val device = PreferenceDataStoreFactory.create { File(noBackupFilesDir, "notifications.preferences_pb") }
        NotificationStore(appPreferences, device)
    }
    val notifications: ReminderNotifications by lazy {
        ReminderNotifications(this, repository, reminders, notificationStore)
    }
}
