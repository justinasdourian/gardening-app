package com.gardeningapp.data.online

/** A record with its contents read. */
internal data class Entry<out T : RecordContents>(val collectionId: String, val id: String, val contents: T)
