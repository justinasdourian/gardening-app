package com.gardeningapp.data.online

import com.gardeningapp.data.entity.SavedRecordEntity

/**
 * Combines the phone's records with the account's. [saved] says what the phone last saved, so which side changed each
 * record: a change on one side is kept, and when both changed, the account's wins. A record is the same one whichever
 * garden it is in, so a moved bed is one bed. See docs/in-progress/accounts/tech-spec.md.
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
    // A collection that wasn't downloaded says nothing about what was deleted from it, so nothing of it is.
    val downloaded = online.map { it.id }.toSet()
    val live = saved.filter { it.collectionId in downloaded && it.fingerprint != DELETED_FINGERPRINT }
    val picked = Picked(phone.map(RecordFormat::read), account, live)
    val leftOut = MergeRules(picked).apply()
    return MergeResult(picked.entries().map(RecordFormat::write), leftOut)
}
