package com.gardeningapp.proof

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/** Opens the database at [path], creating it if it isn't there. */
internal fun openProofDatabase(path: String): ProofDatabase = Room.databaseBuilder<ProofDatabase>(name = path)
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()
