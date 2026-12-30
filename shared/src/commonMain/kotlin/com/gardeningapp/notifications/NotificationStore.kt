package com.gardeningapp.notifications

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/**
 * What the app remembers about notifications. Her switch is in [preferences], which Auto Backup restores. What happened
 * on this phone is in [device], which it doesn't, so a restored phone asks for the permission again.
 */
class NotificationStore(private val preferences: DataStore<Preferences>, private val device: DataStore<Preferences>) {
    /** Her Notifications switch, on until she turns it off. */
    val isOn: Flow<Boolean> = preferences.data.map { it[IS_ON] ?: true }

    /** Whether the app has asked her to turn notifications on. */
    val hasAsked: Flow<Boolean> = device.data.map { it[HAS_ASKED] ?: false }

    suspend fun setOn(isOn: Boolean) {
        preferences.edit { it[IS_ON] = isOn }
    }

    suspend fun markAsked() {
        device.edit { it[HAS_ASKED] = true }
    }

    /** The last day whose notifications were posted, or null before the app first looked. */
    suspend fun lastRun(): LocalDate? = device.data.first()[LAST_RUN]?.let(LocalDate::parse)

    suspend fun setLastRun(day: LocalDate) {
        device.edit { it[LAST_RUN] = day.toString() }
    }

    /** The local time the alarm was last set for, or null when none is set. */
    suspend fun armedAt(): LocalDateTime? = device.data.first()[ARMED_AT]?.let(LocalDateTime::parse)

    suspend fun setArmedAt(time: LocalDateTime?) {
        device.edit { if (time == null) it.remove(ARMED_AT) else it[ARMED_AT] = time.toString() }
    }

    companion object {
        /** Her switch's key, which saving online also reads. */
        internal val IS_ON = booleanPreferencesKey("notifications_on")
        private val HAS_ASKED = booleanPreferencesKey("has_asked_to_notify")
        private val LAST_RUN = stringPreferencesKey("last_notified_day")
        private val ARMED_AT = stringPreferencesKey("alarm_time")
    }
}
