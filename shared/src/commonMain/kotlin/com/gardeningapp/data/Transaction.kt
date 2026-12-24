package com.gardeningapp.data

/** Runs [block] as one write: all of it is saved, or none of it if it throws. */
internal expect suspend fun <R> GardenDatabase.transaction(block: suspend () -> R): R
