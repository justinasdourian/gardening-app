package com.gardeningapp

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.online.AccountPlatform
import com.gardeningapp.data.online.Accounts
import com.gardeningapp.data.timing.TimingClient
import com.gardeningapp.data.timing.TimingSuggestions
import com.gardeningapp.data.timing.ZoneSettings
import com.gardeningapp.notifications.NotificationPermissions
import com.gardeningapp.notifications.NotificationStore
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.scan.Scanning
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The one set of repositories and settings each phone's app holds. [devicePreferences] stay out of the phone's
 * backup, so a restored phone starts them fresh.
 */
class AppContainer(
    database: GardenDatabase,
    preferences: DataStore<Preferences>,
    devicePreferences: DataStore<Preferences>,
    val notificationPermissions: NotificationPermissions,
    timingClient: TimingClient,
    /** Null where packets can't be scanned yet. */
    val scanning: Scanning? = null,
    /** Null where there are no accounts yet. */
    accountPlatform: AccountPlatform? = null,
) {
    val repository: GardenRepository = GardenRepository(database, preferences)
    val seeds: SeedRepository = SeedRepository(database, repository.crops)
    val reminders: ReminderRepository = ReminderRepository(database)
    val animationSettings: AnimationSettings = AnimationSettings(preferences)

    /** What the map says about something done away from it, such as removing a garden. */
    val gardenNotices = MutableStateFlow<Message?>(null)
    val notificationStore: NotificationStore = NotificationStore(preferences, devicePreferences)
    val timing: TimingSuggestions = TimingSuggestions(
        database,
        ZoneSettings(preferences, devicePreferences, repository.gardens),
        timingClient,
        CoroutineScope(Dispatchers.Default + SupervisorJob()),
    )
    val accounts: Accounts? = accountPlatform?.let {
        Accounts(it, database, preferences, devicePreferences, timing.zones::phoneId)
    }
}
