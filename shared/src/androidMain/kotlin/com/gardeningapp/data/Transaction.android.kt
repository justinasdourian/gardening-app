package com.gardeningapp.data

import androidx.room.withTransaction

internal actual suspend fun <R> GardenDatabase.transaction(block: suspend () -> R): R = withTransaction(block)
