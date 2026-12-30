package com.gardeningapp.data.online

/** What one save request carries. */
data class SaveBatch(val collections: List<SavingCollection>, val records: List<RecordChange>)

// The server's limits are 200 records, 50 collections and 250 KB, and the rest of the body needs room too.
private const val MAX_RECORDS = 200
private const val MAX_COLLECTIONS = 50
private const val MAX_BYTES = 200_000
private const val RECORD_OVERHEAD = 120

/**
 * Splits [changes], already in the order to send them, into requests. [incomplete] collections are marked complete
 * only once every record of theirs has gone, so a save that stops partway leaves them hidden. What moved into one of
 * them is removed from where it was no sooner than that request, so it is never in no garden online.
 */
fun saveBatches(changes: List<RecordChange>, incomplete: Set<String>, formatVersion: Int): List<SaveBatch> {
    val arriving = changes.filter { it.contents != null && it.collectionId in incomplete }.map { it.id }.toSet()
    val (held, rest) = changes.partition {
        it.contents == null && it.collectionId !in incomplete && it.id in arriving
    }
    val chunks = packed(pairs(rest) + held.map(::listOf))
    val firstRemoval = chunks.indexOfFirst { chunk -> held.firstOrNull() in chunk }
    val at = if (firstRemoval >= 0) firstRemoval else chunks.lastIndex

    fun batch(records: List<RecordChange>, completing: List<String>): SaveBatch {
        val named = (records.map { it.collectionId } + completing).distinct()
        return SaveBatch(named.map { SavingCollection(it, formatVersion, isComplete = it in completing) }, records)
    }

    val completing = incomplete.toList()
    val batches = chunks.map { batch(it, emptyList()) }.toMutableList()
    val last = chunks.getOrNull(at).orEmpty()
    val named = (last.map { it.collectionId } + completing).distinct()
    // Too many collections for one request: the records go first, then the rest are marked complete in groups.
    if (named.size > MAX_COLLECTIONS) {
        batches.addAll(at + 1, completing.chunked(MAX_COLLECTIONS).map { batch(emptyList(), it) })
    } else if (at >= 0) {
        batches[at] = batch(last, completing)
    } else if (completing.isNotEmpty()) {
        batches += batch(emptyList(), completing)
    }
    return batches
}

/** [units] in as few requests as hold them, each unit whole. */
private fun packed(units: List<List<RecordChange>>): List<List<RecordChange>> {
    val chunks = mutableListOf<MutableList<RecordChange>>()
    var bytes = 0
    for (unit in units) {
        val size = unit.sumOf { RECORD_OVERHEAD + (it.contents?.toString()?.encodeToByteArray()?.size ?: 0) }
        val last = chunks.lastOrNull()
        if (last == null || last.size + unit.size > MAX_RECORDS || bytes + size > MAX_BYTES) {
            chunks += unit.toMutableList()
            bytes = size
        } else {
            last += unit
            bytes += size
        }
    }
    return chunks
}

/** A record's addition and its removal from where it was, which [recordChanges] puts together, go in one request. */
private fun pairs(changes: List<RecordChange>): List<List<RecordChange>> {
    val units = mutableListOf<MutableList<RecordChange>>()
    for (change in changes) {
        val last = units.lastOrNull()
        if (change.contents == null &&
            last?.first()?.id == change.id
        ) {
            last += change
        } else {
            units += mutableListOf(change)
        }
    }
    return units
}
