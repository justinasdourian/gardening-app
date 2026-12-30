package com.gardeningapp.data.online

import com.gardeningapp.data.entity.SavedRecordEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

/**
 * Combines the phone's records with the account's. [saved] says what the phone last saved, so which side changed each
 * record: a change on one side is kept, and when both changed, the account's wins. What the account has deleted stays
 * deleted. A record is the same one whichever garden it is in, so a moved bed is one bed. See
 * docs/in-progress/accounts/tech-spec.md.
 *
 * @throws NewerFormatException when the account holds something this version can't keep.
 */
fun mergeRecords(
    phone: List<OnlineRecord>,
    online: List<DownloadedCollection>,
    saved: List<SavedRecordEntity>,
): MergeResult {
    // Before reading any records: a newer format may mean something else by them.
    if (online.any { it.formatVersion > RecordFormat.VERSION }) throw NewerFormatException()
    val account = online.flatMap { it.records }.map(RecordFormat::read)
    val known = confirmed(saved, online)
    // A collection that wasn't downloaded says nothing about what was deleted from it, so nothing of it is.
    val downloaded = online.map { it.id }.toSet()
    val picked = Picked(
        phone = phone.map(RecordFormat::read),
        account = account,
        // A deletion, or a record sent and refused, is not something the phone last saw online.
        saved = known.filter { it.collectionId in downloaded && it.fingerprint !in NOT_HELD },
        deleted = unseenDeletions(online, known),
    )
    val leftOut = MergeRules(picked).apply()
    val records = picked.entries().map(RecordFormat::write)
    return MergeResult(records, leftOut, givenUp(phone, records, known))
}

private val NOT_HELD = setOf(DELETED_FINGERPRINT, UNSENT_FINGERPRINT)

/**
 * [saved] with the requests that were never answered settled: where the account holds what was sent, it was this
 * phone's own save.
 */
private fun confirmed(saved: List<SavedRecordEntity>, online: List<DownloadedCollection>): List<SavedRecordEntity> {
    val collections = online.associateBy { it.id }
    return saved.mapNotNull { row ->
        val sent = row.sentFingerprint ?: return@mapNotNull row
        val collection = collections[row.collectionId] ?: return@mapNotNull row
        val deletion = collection.deleted.firstOrNull { it.id == row.recordId }
        val live = collection.records.firstOrNull { it.id == row.recordId }
        val change = when {
            sent == DELETED_FINGERPRINT -> deletion?.change
            live != null && RecordFormat.fingerprint(live.contents) == sent -> collection.changes[row.recordId]
            else -> null
        }
        when {
            change != null -> row.copy(fingerprint = sent, changeNumber = change, sentFingerprint = null)
            row.fingerprint == UNSENT_FINGERPRINT -> null
            else -> row.copy(sentFingerprint = null)
        }
    }
}

/** The records the account has deleted since this phone last saw them. */
private fun unseenDeletions(
    online: List<DownloadedCollection>,
    saved: List<SavedRecordEntity>,
): Set<Pair<String, String>> {
    val seen = saved.associate { (it.collectionId to it.recordId) to it.changeNumber }
    return online.flatMap { collection ->
        collection.deleted.filter { it.change > (seen[collection.id to it.id] ?: -1) }.map { it.kind to it.id }
    }.toSet()
}

/** The phone's unsaved changes that [merged] doesn't hold as the phone had them. */
private fun givenUp(
    phone: List<OnlineRecord>,
    merged: List<OnlineRecord>,
    saved: List<SavedRecordEntity>,
): List<OnlineRecord> {
    val kept = merged.associateBy { it.kind to it.id }
    val before = saved.groupBy { it.kind to it.recordId }
    val untouched = Json.encodeToJsonElement(SettingsContents()).jsonObject
    return phone.filter { record ->
        val key = record.kind to record.id
        val print = RecordFormat.fingerprint(record.contents)
        val isUnsaved = before[key].orEmpty().none { it.fingerprint == print }
        val isGone = kept[key]?.let { RecordFormat.fingerprint(it.contents) != print } ?: true
        isUnsaved && isGone && record.contents != untouched
    }
}
