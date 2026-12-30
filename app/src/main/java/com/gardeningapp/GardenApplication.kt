package com.gardeningapp

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStore
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.build
import com.gardeningapp.data.online.SignIn
import com.gardeningapp.data.scan.MlKitPacketReader
import com.gardeningapp.data.timing.HttpTimingClient
import com.gardeningapp.notifications.AndroidNotificationPermissions
import com.gardeningapp.notifications.ReminderNotifications
import com.gardeningapp.online.SaveJobService
import com.gardeningapp.online.androidAccounts
import com.gardeningapp.ui.scan.AndroidPhoneCamera
import com.gardeningapp.ui.scan.PacketScanning
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import io.ktor.client.engine.android.Android
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val Context.appPreferences by preferencesDataStore(name = GardenApplication.PREFERENCES_NAME)

/** Holds the app's single database and [AppContainer]. Manual DI is enough for an app this size. */
class GardenApplication : Application() {
    private val database: GardenDatabase by lazy { GardenDatabase.build(this) }

    /** For work that outlives a screen, such as a notification button. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val container: AppContainer by lazy {
        // Outside Auto Backup, so a restored phone starts fresh.
        val device = PreferenceDataStoreFactory.create { File(noBackupFilesDir, "notifications.preferences_pb") }
        val scanning = PacketScanning(MlKitPacketReader(), AndroidPhoneCamera(this))
        // Debug builds use the service's test copy.
        val isDebug = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        val service = if (isDebug) "https://api-dev.heirloomgarden.app" else "https://api.heirloomgarden.app"
        val accounts = androidAccounts(this, service, scope)
        val timing = HttpTimingClient(Android.create(), service) {
            (accounts?.auth?.token() as? SignIn.Token.Current)?.value
        }
        AppContainer(
            database,
            appPreferences,
            device,
            AndroidNotificationPermissions(this),
            timing,
            scanning,
            accounts,
        )
    }

    override fun onCreate() {
        super.onCreate()
        // Nothing is opened for someone who never signed in.
        if (isSignedIn()) scope.launch { container.accounts?.opened() }
    }

    /** For a change made with no screen up, such as from a notification. */
    fun saveLaterIfSignedIn() {
        if (isSignedIn()) SaveJobService.schedule(this)
    }

    private fun isSignedIn(): Boolean =
        FirebaseApp.getApps(this).isNotEmpty() && FirebaseAuth.getInstance().currentUser != null

    val notifications: ReminderNotifications by lazy {
        ReminderNotifications(this, container.repository, container.reminders, container.notificationStore)
    }

    companion object {
        /** The settings file, without its extension. */
        const val PREFERENCES_NAME = "heirloom"
    }
}
