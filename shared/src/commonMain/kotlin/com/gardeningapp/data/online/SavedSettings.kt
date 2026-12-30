package com.gardeningapp.data.online

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.gardeningapp.data.HarvestBasketKey
import com.gardeningapp.data.HarvestSeedKey
import com.gardeningapp.data.timing.ZoneSettings
import com.gardeningapp.notifications.NotificationStore
import kotlinx.coroutines.flow.first

/** The app settings that are saved online. Facts about this phone, such as what she was asked, aren't. */
internal class SavedSettings(private val preferences: DataStore<Preferences>) {
    suspend fun read(): SettingsContents {
        val saved = preferences.data.first()
        return SettingsContents(
            isNotificationsOn = saved[NotificationStore.IS_ON] ?: true,
            isSuggestionsOn = saved[ZoneSettings.IS_ON] ?: true,
            isHarvestBasketOn = saved[HarvestBasketKey] ?: true,
            harvestSeed = saved[HarvestSeedKey],
        )
    }

    suspend fun write(contents: SettingsContents) {
        preferences.edit {
            it[NotificationStore.IS_ON] = contents.isNotificationsOn
            it[ZoneSettings.IS_ON] = contents.isSuggestionsOn
            it[HarvestBasketKey] = contents.isHarvestBasketOn
            // With none saved, the phone's own stays.
            contents.harvestSeed?.let { seed -> it[HarvestSeedKey] = seed }
        }
    }
}
