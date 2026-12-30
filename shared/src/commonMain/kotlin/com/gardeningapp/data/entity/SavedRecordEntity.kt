package com.gardeningapp.data.entity

import androidx.room.Entity

/**
 * What this phone last saved online for one record, to tell what has changed since. [recordId] is the row's `uid`, or
 * the type for a usual timing.
 */
@Entity(tableName = "saved_records", primaryKeys = ["collectionId", "recordId"])
data class SavedRecordEntity(
    val collectionId: String,
    val recordId: String,
    val fingerprint: String,
    val changeNumber: Long,
)
