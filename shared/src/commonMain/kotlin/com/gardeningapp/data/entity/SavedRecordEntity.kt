package com.gardeningapp.data.entity

import androidx.room.Entity

/**
 * What this phone last saved online for one record, to tell what has changed since. [recordId] is the row's `uid`, or
 * the type for a usual timing. [kind] is what the server calls the record, which it needs even once the row is gone.
 * [sentFingerprint] is what was sent in a request that hasn't been answered, so the server may or may not have it.
 */
@Entity(tableName = "saved_records", primaryKeys = ["collectionId", "recordId"])
data class SavedRecordEntity(
    val collectionId: String,
    val recordId: String,
    val kind: String,
    val fingerprint: String,
    val changeNumber: Long,
    val sentFingerprint: String? = null,
)
