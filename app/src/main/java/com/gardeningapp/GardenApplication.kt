package com.gardeningapp

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStore
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.build
import com.gardeningapp.data.scan.MlKitPacketReader
import com.gardeningapp.move.GardenMove
import com.gardeningapp.move.OpenScreens
import com.gardeningapp.notifications.AndroidNotificationPermissions
import com.gardeningapp.notifications.ReminderNotifications
import com.gardeningapp.ui.scan.AndroidPhoneCamera
import com.gardeningapp.ui.scan.PacketScanning
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.appPreferences by preferencesDataStore(name = GardenApplication.PREFERENCES_NAME)

/** Holds the app's single database and [AppContainer]. Manual DI is enough for an app this size. */
class GardenApplication : Application() {
    val database: GardenDatabase by lazy { GardenDatabase.build(this) }

    /** Whether the garden has moved to the renamed app. */
    val move: GardenMove by lazy { GardenMove(this) }

    val screens = OpenScreens()

    /** For work that outlives a screen, such as a notification button. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val container: AppContainer by lazy {
        // Outside Auto Backup, so a restored phone starts fresh.
        val device = PreferenceDataStoreFactory.create { File(noBackupFilesDir, "notifications.preferences_pb") }
        val scanning = PacketScanning(MlKitPacketReader(), AndroidPhoneCamera(this))
        AppContainer(database, appPreferences, device, AndroidNotificationPermissions(this), scanning)
    }

    val notifications: ReminderNotifications by lazy {
        ReminderNotifications(
            this,
            container.repository,
            container.reminders,
            container.notificationStore,
            isSteppedAside = { move.isSteppedAside },
        )
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(screens)
    }

    companion object {
        /** The settings file, without its extension. */
        const val PREFERENCES_NAME = "heirloom"
    }
}
