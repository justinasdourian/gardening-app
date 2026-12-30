package com.gardeningapp.data.online

import com.gardeningapp.data.entity.SavedRecordEntity
import kotlinx.serialization.json.JsonObject

/**
 * One record to send: what it holds now, or null for one she deleted. [base] is the server's change number the phone
 * last saw for it, 0 for a new one.
 */
data class RecordChange(
    val collectionId: String,
    val id: String,
    val kind: String,
    val base: Long,
    val contents: JsonObject?,
)

/**
 * What has changed on the phone since it [saved] online. New and changed records come first, parents before what
 * points at them, then deletions the other way round. So a save that stops partway still leaves a garden that can be
 * restored, and a moved bed is added to its new garden before it leaves the old one.
 */
fun recordChanges(records: List<OnlineRecord>, saved: List<SavedRecordEntity>): List<RecordChange> {
    val before = saved.associateBy { it.collectionId to it.recordId }
    val changed = records.mapNotNull { record ->
        val last = before[record.collectionId to record.id]
        if (last?.fingerprint == RecordFormat.fingerprint(record.contents)) return@mapNotNull null
        RecordChange(record.collectionId, record.id, record.kind, last?.changeNumber ?: 0, record.contents)
    }
    val kept = records.mapTo(mutableSetOf()) { it.collectionId to it.id }
    val deleted = saved.filter { it.collectionId to it.recordId !in kept }
        .map { RecordChange(it.collectionId, it.recordId, it.kind, it.changeNumber, contents = null) }
    return changed.sortedBy { order(it.kind) } + deleted.sortedByDescending { order(it.kind) }
}

private fun order(kind: String): Int = RecordKind.entries.indexOfFirst { it.saved == kind }
