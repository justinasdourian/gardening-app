package com.gardeningapp.data.online

import com.gardeningapp.data.entity.SavedRecordEntity

/** Which record this is, whatever collection it is in. */
internal data class RecordKey(val kind: RecordKind, val id: String)

/** The record picked for a key. [isPhone] is true when it isn't what the account holds. */
internal data class Candidate(val entry: Entry<RecordContents>, val isPhone: Boolean)

/** For each record, the side that wins before the garden's rules are applied. */
internal class Picked(
    phone: List<Entry<RecordContents>>,
    account: List<Entry<RecordContents>>,
    saved: List<SavedRecordEntity>,
    /** Kinds and IDs of the records the account has deleted since this phone last saw them. */
    private val deleted: Set<Pair<String, String>>,
) {
    private val phone = phone.associateBy { it.key }
    private val account = inBedGardens(account.groupBy { it.key })
    private val saved = saved.groupBy { it.kind to it.recordId }
    private val winners = LinkedHashMap<RecordKey, Candidate>()

    init {
        for (key in this.account.keys + this.phone.keys) pick(key)?.let { winners[key] = it }
    }

    operator fun get(kind: RecordKind, id: String): Candidate? = winners[RecordKey(kind, id)]

    fun all(kind: RecordKind): List<Candidate> = winners.filterKeys { it.kind == kind }.values.toList()

    fun entries(): List<Entry<RecordContents>> = winners.values.map { it.entry }

    fun put(candidate: Candidate) {
        winners[candidate.entry.key] = candidate
    }

    fun put(entry: Entry<RecordContents>) {
        put(Candidate(entry, winners[entry.key]?.isPhone ?: false))
    }

    fun remove(entry: Entry<RecordContents>) {
        winners.remove(entry.key)
    }

    /** The account's own version, or null when it has none. */
    fun online(kind: RecordKind, id: String): Candidate? =
        account[RecordKey(kind, id)]?.let { Candidate(it.first(), isPhone = false) }

    /** Whether this record has ever been online, as far as this phone and the account know. */
    fun wasOnline(kind: RecordKind, id: String): Boolean =
        RecordKey(kind, id) in account || saved.containsKey(kind.saved to id)

    /** The account's version, else the phone's, for bringing back something another record needs. */
    fun either(kind: RecordKind, id: String): Candidate? =
        online(kind, id) ?: phone[RecordKey(kind, id)]?.let { Candidate(it, isPhone = true) }

    private fun pick(key: RecordKey): Candidate? {
        val mine = phone[key]
        val theirs = account[key].orEmpty()
        val last = saved[key.kind.saved to key.id].orEmpty()
        // Not there at all means the phone sends it again. Only one marked deleted is gone.
        if (theirs.isEmpty()) {
            if (key.kind.saved to key.id in deleted) return null
            return mine?.let { Candidate(it, isPhone = true) }
        }
        if (last.isEmpty()) return Candidate(theirs.first(), isPhone = false)
        val print = last.first().fingerprint
        val before = last.map { it.collectionId }.toSet()
        // A save that stopped partway through a move leaves it in both gardens. The new one is the move.
        val there = theirs.firstOrNull { it.collectionId !in before } ?: theirs.first()
        val online = theirs.firstOrNull { print(it) != print } ?: there
        val isUnchangedOnline = print(online) == print && there.collectionId in before
        if (mine == null) return Candidate(online, isPhone = false).takeUnless { isUnchangedOnline }
        val contents = if (print(mine) != print && print(online) == print) mine.contents else online.contents
        // A bed the account archived stays in the account's garden.
        val isArchived = (online.contents as? BedContents)?.archivedDate != null
        val isMoved = mine.collectionId !in before && there.collectionId in before && !isArchived
        val collectionId = if (isMoved) mine.collectionId else there.collectionId
        val winner = Entry(collectionId, key.id, contents)
        return Candidate(winner, isPhone = contents != online.contents || collectionId != there.collectionId)
    }

    /**
     * A move saved in more than one request can leave a planting, reminder or harvest in both gardens. The copy in its
     * bed's garden comes first.
     */
    private fun inBedGardens(
        records: Map<RecordKey, List<Entry<RecordContents>>>,
    ): Map<RecordKey, List<Entry<RecordContents>>> {
        fun first(kind: RecordKind, id: String) = records[RecordKey(kind, id)]?.first()?.contents
        fun bedGarden(contents: RecordContents): String? = when (contents) {
            is PlantingContents -> records[RecordKey(RecordKind.Bed, contents.bedId)]?.first()?.collectionId
            is ReminderContents -> first(RecordKind.Planting, contents.plantingId)?.let(::bedGarden)
            is HarvestContents -> first(RecordKind.Planting, contents.plantingId)?.let(::bedGarden)
            else -> null
        }
        return records.mapValues { (_, copies) ->
            if (copies.size == 1) return@mapValues copies
            val garden = bedGarden(copies.first().contents)
            copies.sortedByDescending { it.collectionId == garden }
        }
    }

    private fun print(entry: Entry<RecordContents>) = RecordFormat.fingerprint(RecordFormat.write(entry).contents)

    private val Entry<RecordContents>.key get() = RecordKey(contents.kind, id)
}
