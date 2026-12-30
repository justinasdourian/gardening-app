package com.gardeningapp.data.online

/** A record the account has deleted, with the change number of the deletion. */
data class DeletedRecord(val id: String, val kind: String, val change: Long)

/**
 * A garden, her seeds or her settings as downloaded. [records] are the ones it holds, [changes] their change numbers by
 * record ID, and [deleted] the ones the server marks deleted.
 */
data class DownloadedCollection(
    val id: String,
    val formatVersion: Int,
    val records: List<OnlineRecord>,
    val changes: Map<String, Long> = emptyMap(),
    val deleted: List<DeletedRecord> = emptyList(),
)
