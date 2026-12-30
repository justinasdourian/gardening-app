package com.gardeningapp

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.timing.TimingClient
import com.gardeningapp.data.timing.TimingSuggestions
import com.gardeningapp.data.timing.ZoneSettings
import com.gardeningapp.notifications.NotificationPermissions
import com.gardeningapp.notifications.NotificationStore
import com.gardeningapp.ui.scan.Scanning
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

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
) {
    val repository: GardenRepository = GardenRepository(database, preferences)
    val seeds: SeedRepository = SeedRepository(database, repository.crops)
    val reminders: ReminderRepository = ReminderRepository(database)
    val animationSettings: AnimationSettings = AnimationSettings(preferences)
    val notificationStore: NotificationStore = NotificationStore(preferences, devicePreferences)
    val timing: TimingSuggestions = TimingSuggestions(
        database,
        ZoneSettings(preferences, devicePreferences, repository.gardens),
        timingClient,
        CoroutineScope(Dispatchers.Default + SupervisorJob()),
    )
}
