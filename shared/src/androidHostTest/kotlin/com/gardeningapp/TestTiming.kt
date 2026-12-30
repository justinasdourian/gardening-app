package com.gardeningapp

import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenList
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.timing.SuggestionError
import com.gardeningapp.data.timing.TimingClient
import com.gardeningapp.data.timing.TimingReply
import com.gardeningapp.data.timing.TimingSuggestions
import com.gardeningapp.data.timing.ZoneSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Timing suggestions for a test, offline unless [client] answers. */
internal fun testTiming(
    db: GardenDatabase,
    zones: ZoneSettings =
        ZoneSettings(InMemoryPreferences(), InMemoryPreferences(), GardenList(db, InMemoryPreferences())),
    client: TimingClient = TimingClient { _, _ -> TimingReply.Failed(SuggestionError.Offline) },
) = TimingSuggestions(db, zones, client, CoroutineScope(Dispatchers.Default + SupervisorJob()))
