package com.gardeningapp.data.online

import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.entity.OnlineCollectionEntity
import com.gardeningapp.data.entity.SavedRecordEntity
import com.gardeningapp.data.transaction
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** A copy of her account: every collection ready to restore, with everything in it. */
data class AccountCopy(val account: AccountClient.Account, val collections: List<DownloadedCollection>)

/** What came of catching up. */
data class CaughtUp(
    val leftOut: List<LeftOutPlanting>,
    /** The garden the account changed last, by permanent ID. */
    val latestGardenId: String?,
)

/**
 * Brings the phone up to the account: downloads it, merges, sends the server what the phone gives up, and writes the
 * result. Nothing on the phone changes if any of that fails. Hold the saver's lock while calling.
 */
internal class CatchUp(
    private val db: GardenDatabase,
    private val records: RecordStore,
    private val client: AccountClient,
    private val session: AccountSession,
    private val account: AccountStore,
    private val clock: Clock = Clock.System,
) {
    /** Downloads everything ready to restore in [account]. */
    suspend fun download(account: AccountClient.Account): AccountReply<AccountCopy> {
        val collections = account.collections.map { collection ->
            when (val reply = session.call { client.records(it, collection.id) }) {
                is AccountReply.Problem -> return reply
                is AccountReply.Ok -> reply.value
            }
        }
        return AccountReply.Ok(AccountCopy(account, collections))
    }

    /**
     * Merges [copy] into the phone. A change she makes meanwhile means reading the phone again and merging again.
     *
     * @throws NewerFormatException when the account holds something this version can't keep.
     */
    suspend fun apply(copy: AccountCopy, isFromOtherAccount: Boolean = false): AccountReply<CaughtUp> {
        repeat(ATTEMPTS - 1) {
            try {
                return applyOnce(copy, isFromOtherAccount)
            } catch (_: PhoneChangedException) {
                // She typed something while this ran.
            }
        }
        return try {
            applyOnce(copy, isFromOtherAccount)
        } catch (_: PhoneChangedException) {
            AccountReply.Problem(AccountProblem.Failed)
        }
    }

    /**
     * Gives every record a new permanent ID, and forgets what was saved, so they are saved to this account as copies.
     * The other account's are left as they are. Records in [except] are already this account's.
     */
    suspend fun makeCopies(except: Set<String> = emptySet()) {
        db.transaction {
            copyRecords(db.recordDao(), except)
            db.onlineDao().forgetRecords()
            db.onlineDao().forgetCollections()
        }
    }

    private suspend fun applyOnce(copy: AccountCopy, isFromOtherAccount: Boolean): AccountReply<CaughtUp> {
        val accountId = copy.account.id
        val rows = db.onlineDao().collections().filter { it.accountId == accountId }
        val phone = records.read(idFor(SEEDS, copy, rows), idFor(SETTINGS, copy, rows))
        // What another account saved says nothing about this one.
        val saved = if (isFromOtherAccount) emptyList() else db.onlineDao().savedRecords()
        val merged = mergeRecords(phone.records, copy.collections, saved)
        val problem = sendGivenUp(merged.givenUp, copy)
        if (problem != null) return AccountReply.Problem(problem)
        records.write(merged.records, phone) {
            if (isFromOtherAccount) {
                makeCopies(except = copy.collections.flatMap { it.records }.map { it.id }.toSet())
            }
            note(copy, rows)
            // Stored before the write is done, so closing the app can't lose the list.
            account.addLeftOut(merged.leftOut)
        }
        noteSettings(copy)
        return AccountReply.Ok(CaughtUp(merged.leftOut, latestGarden(copy)))
    }

    /** Sends the records the phone gives up, before it gives them up. */
    private suspend fun sendGivenUp(givenUp: List<OnlineRecord>, copy: AccountCopy): AccountProblem? {
        if (givenUp.isEmpty()) return null
        val held = copy.collections.associateBy { it.id }
        val kinds = copy.account.collections.associate { it.id to it.kind }
        // A record of a garden the account never had goes with another of hers, but never with her settings,
        // where the same ID can mean another kind.
        val spare = copy.account.collections.firstOrNull { it.kind != SETTINGS }?.id ?: return null
        val changes = givenUp.map {
            val collectionId = if (it.collectionId in held) it.collectionId else spare
            RecordChange(collectionId, it.id, it.kind, base = 0, contents = it.contents)
        }.distinctBy { it.collectionId to it.id }
        val settings = changes.filter { kinds[it.collectionId] == SETTINGS }
        for (batch in saveBatches((changes - settings.toSet()) + settings, emptySet(), RecordFormat.VERSION)) {
            val reply = session.call { client.saveLeftOut(it, batch.collections, batch.records) }
            if (reply is AccountReply.Problem) return reply.problem
        }
        return null
    }

    /**
     * Notes that the phone has what the account holds, so only what the merge changed is sent. An upload of this
     * phone's that never finished stays noted as it was, except seeds or settings the account has its own of: it
     * takes only one of each.
     */
    private suspend fun note(copy: AccountCopy, rows: List<OnlineCollectionEntity>) {
        val dao = db.onlineDao()
        val downloaded = copy.collections.map { it.id }.toSet()
        val held = copy.account.collections.map { it.kind }.toSet() - GARDEN
        val unfinished = rows.filter { it.savedAt == null && it.id !in downloaded && it.kind !in held }
        val kept = unfinished.map { it.id }.toSet()
        val keptRecords = dao.savedRecords().filter { it.collectionId in kept }
        dao.forgetRecords()
        dao.forgetCollections()
        dao.putRecords(keptRecords + copy.collections.flatMap(::savedRows).filter { it.kind != SETTINGS_KIND })
        val latest = copy.account.collections.associateBy { it.id }
        dao.put(
            unfinished + copy.collections.map { collection ->
                val held = latest.getValue(collection.id)
                OnlineCollectionEntity(
                    id = collection.id,
                    kind = held.kind,
                    accountId = copy.account.id,
                    changeNumber = maxOf(held.lastChange, highest(collection)),
                    savedAt = held.lastSavedAt ?: clock.now().toString(),
                )
            },
        )
    }

    /** The settings row waits until the settings themselves are written, which the transaction can't cover. */
    private suspend fun noteSettings(copy: AccountCopy) {
        db.onlineDao().putRecords(copy.collections.flatMap(::savedRows).filter { it.kind == SETTINGS_KIND })
    }

    private fun savedRows(collection: DownloadedCollection): List<SavedRecordEntity> {
        val live = collection.records.map {
            val change = collection.changes[it.id] ?: 0
            SavedRecordEntity(collection.id, it.id, it.kind, RecordFormat.fingerprint(it.contents), change)
        }
        val deleted = collection.deleted.map {
            SavedRecordEntity(collection.id, it.id, it.kind, DELETED_FINGERPRINT, it.change)
        }
        return live + deleted
    }

    private fun highest(collection: DownloadedCollection): Long =
        (collection.changes.values + collection.deleted.map { it.change }).maxOrNull() ?: 0

    @OptIn(ExperimentalUuidApi::class)
    private fun idFor(kind: String, copy: AccountCopy, rows: List<OnlineCollectionEntity>): String =
        copy.account.collections.firstOrNull { it.kind == kind }?.id
            ?: rows.firstOrNull { it.kind == kind }?.id
            ?: Uuid.random().toString()

    private fun latestGarden(copy: AccountCopy): String? = copy.account.collections
        .filter { it.kind == GARDEN }
        .maxByOrNull { it.lastSavedAt.orEmpty() }
        ?.id

    private companion object {
        const val ATTEMPTS = 3
        val SETTINGS_KIND = RecordKind.Settings.saved
    }
}
