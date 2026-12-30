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

/** What [SavedRecordEntity.fingerprint] holds once a record's deletion is saved. No real fingerprint is this. */
internal const val DELETED_FINGERPRINT = "deleted"

/** What it holds for a record that has been sent and never confirmed. No real fingerprint is this either. */
internal const val UNSENT_FINGERPRINT = ""

/**
 * What has changed on the phone since it [saved] online. New and changed records come first, parents before what
 * points at them, then deletions the other way round. So a save that stops partway still leaves a garden that can be
 * restored. A moved bed leaves its old garden straight after it is added to the new one, so that one request holds
 * both and it is never in two gardens online.
 *
 * A record [saved] as deleted is new again if it comes back, such as through Undo, and is sent on top of the change
 * number of its deletion, which the server still holds.
 */
fun recordChanges(records: List<OnlineRecord>, saved: List<SavedRecordEntity>): List<RecordChange> {
    val before = saved.associateBy { it.collectionId to it.recordId }
    val changed = records.mapNotNull { record ->
        val last = before[record.collectionId to record.id]
        // One sent and never answered goes again, whatever she has done since.
        val isAnswered = last != null && last.sentFingerprint == null
        if (isAnswered && last.fingerprint == RecordFormat.fingerprint(record.contents)) return@mapNotNull null
        RecordChange(record.collectionId, record.id, record.kind, last?.changeNumber ?: 0, record.contents)
    }
    val kept = records.mapTo(mutableSetOf()) { it.collectionId to it.id }
    val deleted = saved
        .filter { it.sentFingerprint != null || it.fingerprint !in setOf(DELETED_FINGERPRINT, UNSENT_FINGERPRINT) }
        .filter { it.collectionId to it.recordId !in kept }
        .map { RecordChange(it.collectionId, it.recordId, it.kind, it.changeNumber, contents = null) }
    val added = changed.sortedBy { order(it.kind) }
    val leaving = deleted.filter { it.kind == RecordKind.Bed.saved }.associateBy { it.id }
    val moved = added.filter { it.kind == RecordKind.Bed.saved }.mapNotNull { leaving[it.id] }.toSet()
    val paired = added.flatMap { listOfNotNull(it, leaving[it.id]?.takeIf { gone -> gone in moved }) }
    return paired + (deleted - moved).sortedByDescending { order(it.kind) }
}

private fun order(kind: String): Int = RecordKind.entries.indexOfFirst { it.saved == kind }
