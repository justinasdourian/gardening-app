package com.gardeningapp.data

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection

internal actual suspend fun <R> GardenDatabase.transaction(block: suspend () -> R): R =
    useWriterConnection { connection -> connection.immediateTransaction { block() } }
