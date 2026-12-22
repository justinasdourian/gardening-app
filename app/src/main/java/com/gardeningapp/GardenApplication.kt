package com.gardeningapp

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.scan.MlKitPacketReader
import com.gardeningapp.data.scan.PacketReader

private val Context.appPreferences by preferencesDataStore(name = "heirloom")

/** Holds the app's single database and repositories. Manual DI is enough for one screen. */
class GardenApplication : Application() {
    private val database: GardenDatabase by lazy { GardenDatabase.build(this) }

    val repository: GardenRepository by lazy { GardenRepository(database, appPreferences) }
    val seeds: SeedRepository by lazy { SeedRepository(database, repository.crops) }
    val reminders: ReminderRepository by lazy { ReminderRepository(database) }
    val packetReader: PacketReader by lazy { MlKitPacketReader() }
}
