package com.gardeningapp.notifications

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.gardeningapp.data.InMemoryPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class NotificationStoreTest {
    private val device = InMemoryPreferences()
    private val store = NotificationStore(InMemoryPreferences(), device)
    private val alarmKey = stringPreferencesKey("alarm_time")
    private val lastRunKey = stringPreferencesKey("last_notified_day")

    @Test
    fun `an alarm time is read and written back as the same text Java wrote`() = runTest {
        // What java.time wrote in the Android app before PR 2, seconds left out.
        device.edit { it[alarmKey] = "2026-12-24T10:00" }

        val read = store.armedAt()
        store.setArmedAt(read)

        assertEquals(LocalDateTime(2026, 12, 24, 10, 0), read)
        assertEquals("2026-12-24T10:00", device.data.first()[alarmKey])
    }

    @Test
    fun `the last notified day is stored as a plain date`() = runTest {
        store.setLastRun(LocalDate(2026, 12, 24))

        assertEquals("2026-12-24", device.data.first()[lastRunKey])
        assertEquals(LocalDate(2026, 12, 24), store.lastRun())
    }
}
