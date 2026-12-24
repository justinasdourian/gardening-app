package com.gardeningapp.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import java.util.concurrent.ThreadLocalRandom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val HarvestBasketKey = booleanPreferencesKey("harvest_basket_animation")
private val HarvestSeedKey = longPreferencesKey("harvest_basket_seed")

/** The animation switches, and this phone's run of luck. Both live with her preferences, so backups carry them. */
class AnimationSettings(private val preferences: DataStore<Preferences>) {
    /** Whether logging a harvest plays the basket. On until she turns it off. */
    val isHarvestBasketOn: Flow<Boolean> = preferences.data.map { it[HarvestBasketKey] ?: true }

    suspend fun setHarvestBasketOn(isOn: Boolean) {
        preferences.edit { it[HarvestBasketKey] = isOn }
    }

    /** The seed for [harvestPlayAt], picked the first time it is needed and the same ever after. */
    suspend fun harvestSeed(): Long {
        // Picked inside the edit, so two callers can't get different ones.
        val saved = preferences.edit { values ->
            if (HarvestSeedKey !in values) values[HarvestSeedKey] = ThreadLocalRandom.current().nextLong()
        }
        return checkNotNull(saved[HarvestSeedKey]) { "The edit saves a seed" }
    }
}
