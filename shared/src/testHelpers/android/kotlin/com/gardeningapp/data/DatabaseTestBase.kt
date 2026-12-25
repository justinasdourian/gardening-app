package com.gardeningapp.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Before

abstract class DatabaseTestBase {
    protected lateinit var db: GardenDatabase

    /** Empty preferences for each test, standing in for a new install. */
    protected lateinit var preferences: DataStore<Preferences>

    @Before
    fun openDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, GardenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferences = InMemoryPreferences()
    }

    @After
    fun closeDatabase() {
        db.close()
    }
}
