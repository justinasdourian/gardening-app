package com.gardeningapp

import android.app.Application
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenRepository

/** Holds the app's single database and repository. Manual DI is enough for one screen. */
class GardenApplication : Application() {
    val repository: GardenRepository by lazy { GardenRepository(GardenDatabase.build(this)) }
}
