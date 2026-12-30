package com.gardeningapp.data.online

/** What one save request carries. */
data class SaveBatch(val collections: List<SavingCollection>, val records: List<RecordChange>)

// The server's limits are 500 records, 50 collections and 1 MB, and the rest of the body needs room too.
private const val MAX_RECORDS = 500
private const val MAX_COLLECTIONS = 50
private const val MAX_BYTES = 900_000
private const val RECORD_OVERHEAD = 120

/**
 * Splits [changes], already in the order to send them, into requests. [incomplete] collections are marked complete
 * only once every record has gone, so a save that stops partway leaves them hidden.
 */
fun saveBatches(changes: List<RecordChange>, incomplete: Set<String>, formatVersion: Int): List<SaveBatch> {
    val chunks = mutableListOf<MutableList<RecordChange>>()
    var bytes = 0
    for (change in changes) {
        val size = RECORD_OVERHEAD + (change.contents?.toString()?.encodeToByteArray()?.size ?: 0)
        val last = chunks.lastOrNull()
        if (last == null || last.size == MAX_RECORDS || bytes + size > MAX_BYTES) {
            chunks += mutableListOf(change)
            bytes = size
        } else {
            last += change
            bytes += size
        }
    }

    fun batch(records: List<RecordChange>, completing: List<String>): SaveBatch {
        val named = (records.map { it.collectionId } + completing).distinct()
        return SaveBatch(named.map { SavingCollection(it, formatVersion, isComplete = it in completing) }, records)
    }

    val completing = incomplete.toList()
    val earlier = chunks.dropLast(1).map { batch(it, emptyList()) }
    val last = chunks.lastOrNull().orEmpty()
    val named = (last.map { it.collectionId } + completing).distinct()
    // Too many collections for one request: the records go first, then the rest are marked complete in groups.
    if (named.size <= MAX_COLLECTIONS) {
        return if (named.isEmpty()) earlier else earlier + batch(last, completing)
    }
    val records = if (last.isEmpty()) earlier else earlier + batch(last, emptyList())
    return records + completing.chunked(MAX_COLLECTIONS).map { batch(emptyList(), it) }
}
