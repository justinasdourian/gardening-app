package com.gardeningapp.data.timing

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Whether suggestions are on, her ZIP code and zone, and this phone's ID for them. The screens reach all of these only
 * through here, so they can move to the garden later. [devicePreferences] stay out of the phone's backup, so a new
 * phone gets its own ID.
 */
class ZoneSettings(
    private val preferences: DataStore<Preferences>,
    private val devicePreferences: DataStore<Preferences>,
) {
    /** On until she turns it off. Nothing is sent until she asks. */
    val isOn: Flow<Boolean> = preferences.data.map { it[IS_ON] ?: true }

    /** Five digits, or null when she hasn't entered one. */
    val zipCode: Flow<String?> = preferences.data.map { it[ZIP_CODE] }

    /** Such as "7b", or null when not set. */
    val zone: Flow<String?> = preferences.data.map { it[ZONE] }

    suspend fun setOn(isOn: Boolean) {
        preferences.edit { it[IS_ON] = isOn }
    }

    /** Saves a ZIP code with the zone it looked up to. */
    suspend fun setZip(zipCode: String, zone: String) {
        require(zipCode.length == ZIP_LENGTH && zipCode.all(Char::isDigit)) { "A ZIP code is five digits" }
        preferences.edit {
            it[ZIP_CODE] = zipCode
            it[ZONE] = requireZone(zone)
        }
    }

    /** A zone she picked herself. Her ZIP code stays. */
    suspend fun setZone(zone: String) {
        preferences.edit { it[ZONE] = requireZone(zone) }
    }

    /** A random ID, made the first time it is needed. */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun phoneId(): String {
        val saved = devicePreferences.edit { if (it[PHONE_ID] == null) it[PHONE_ID] = Uuid.random().toString() }
        return requireNotNull(saved[PHONE_ID]) { "No phone ID" }
    }

    private fun requireZone(zone: String): String = zone.also { require(ZONE_NAME.matches(it)) { "Not a zone: $it" } }

    private companion object {
        val IS_ON = booleanPreferencesKey("suggestions_on")
        val ZIP_CODE = stringPreferencesKey("zip_code")
        val ZONE = stringPreferencesKey("zone")
        val PHONE_ID = stringPreferencesKey("phone_id")
        val ZONE_NAME = Regex("([1-9]|1[0-3])[ab]?")
        const val ZIP_LENGTH = 5
    }
}
