package com.gardeningapp.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Before

abstract class DatabaseTestBase {
    protected lateinit var db: GardenDatabase

    /** A fresh preferences file for each test, standing in for a new install. */
    protected lateinit var preferences: DataStore<Preferences>
    protected lateinit var preferencesFile: File
    private val preferencesScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Before
    fun openDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, GardenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferencesFile = File.createTempFile("heirloom", ".preferences_pb").also { it.delete() }
        preferences = PreferenceDataStoreFactory.create(scope = preferencesScope, produceFile = { preferencesFile })
    }

    @After
    fun closeDatabase() {
        db.close()
        preferencesScope.cancel()
        preferencesFile.delete()
    }
}
