package com.gardeningapp.data.timing

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.gardeningapp.data.GardenList
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Whether suggestions are on, the open garden's ZIP code and zone, and this phone's ID for them. The screens reach all
 * of these only through here. [devicePreferences] stay out of the phone's backup, so a new phone gets its own ID.
 */
class ZoneSettings(
    private val preferences: DataStore<Preferences>,
    private val devicePreferences: DataStore<Preferences>,
    private val gardens: GardenList,
) {
    /** On until she turns it off. Nothing is sent until she asks. */
    val isOn: Flow<Boolean> = preferences.data.map { it[IS_ON] ?: true }

    /** Five digits, or null when she hasn't entered one. */
    val zipCode: Flow<String?> = gardens.openGarden.map { it?.zipCode }.distinctUntilChanged()

    /** Such as "7b", or null when not set. */
    val zone: Flow<String?> = gardens.openGarden.map { it?.zone }.distinctUntilChanged()

    suspend fun setOn(isOn: Boolean) {
        preferences.edit { it[IS_ON] = isOn }
    }

    /** Saves a ZIP code with the zone it looked up to. */
    suspend fun setZip(zipCode: String, zone: String) {
        require(zipCode.length == ZIP_LENGTH && zipCode.all(Char::isDigit)) { "A ZIP code is five digits" }
        gardens.setZone(requireZone(zone), zipCode)
    }

    /** A zone she picked herself. Her ZIP code stays. */
    suspend fun setZone(zone: String) {
        gardens.setZone(requireZone(zone))
    }

    /** The zone of the garden a bed is in, which is what a suggestion for it is asked for. */
    internal suspend fun zoneOfBed(bedId: Long): String? = gardens.zoneOfBed(bedId)

    /** The ZIP code and zone of the garden a bed is in, to fill in the sheet that asks for them. */
    suspend fun placeOfBed(bedId: Long): Pair<String?, String?> = gardens.placeOfBed(bedId)

    /** Saves to the garden a bed is in, whichever is open. A null [zipCode] keeps the one it has. */
    suspend fun setForBed(bedId: Long, zipCode: String?, zone: String) {
        val gardenId = gardens.gardenOfBed(bedId) ?: return
        gardens.setGardenZone(gardenId, requireZone(zone), zipCode)
    }

    /** A random ID, made the first time it is needed. */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun phoneId(): String {
        val saved = devicePreferences.edit { if (it[PHONE_ID] == null) it[PHONE_ID] = Uuid.random().toString() }
        return requireNotNull(saved[PHONE_ID]) { "No phone ID" }
    }

    private fun requireZone(zone: String): String = zone.also { require(ZONE_NAME.matches(it)) { "Not a zone: $it" } }

    companion object {
        /** The suggestions switch's key, which saving online also reads. */
        internal val IS_ON = booleanPreferencesKey("suggestions_on")
        private val PHONE_ID = stringPreferencesKey("phone_id")
        private val ZONE_NAME = Regex("([1-9]|1[0-3])[ab]?")
        private const val ZIP_LENGTH = 5
    }
}
