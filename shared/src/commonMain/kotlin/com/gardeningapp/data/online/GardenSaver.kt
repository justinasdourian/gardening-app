package com.gardeningapp.data.online

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.entity.OnlineCollectionEntity
import com.gardeningapp.data.entity.SavedRecordEntity
import com.gardeningapp.data.transaction
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

/** The tables whose rows are saved online. */
private val SAVED_TABLES = arrayOf(
    "gardens",
    "beds",
    "crops",
    "seed_packets",
    "saved_reminders",
    "plantings",
    "reminders",
    "harvests",
    "usual_reminders",
    "kept_links",
)

internal const val GARDEN = "garden"
internal const val SEEDS = "seeds"
internal const val SETTINGS = "settings"

/**
 * Saves what has changed on the phone to her account, a few seconds after it changes. It compares every record with
 * what was last saved, so nothing is missed, and a save that stops partway is finished by the next one. Where the
 * account has moved on, the phone catches up with it first.
 */
class GardenSaver(
    private val db: GardenDatabase,
    private val preferences: DataStore<Preferences>,
    private val records: RecordStore,
    private val account: AccountStore,
    private val client: AccountClient,
    private val auth: SignIn,
    phoneId: suspend () -> String,
    private val scope: CoroutineScope,
    /** Asks the phone to save later, in case the app closes or there is no connection. */
    private val saveLater: () -> Unit,
    private val clock: Clock = Clock.System,
    private val quiet: Duration = 3.seconds,
) {
    private val session = AccountSession(auth, phoneId)
    private val catchUp = CatchUp(db, records, client, session, account, clock)
    private val mutex = Mutex()
    private val state = MutableStateFlow(SaveStatus.Idle)
    private val replaced = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var watching: Job? = null
    private var retry: Job? = null
    private var failures = 0

    val status: StateFlow<SaveStatus> = state.asStateFlow()

    /** Each time catching up replaces what is on the phone, so a pending Undo no longer means anything. */
    val phoneReplaced: SharedFlow<Unit> = replaced.asSharedFlow()

    /** For something other than a save that replaced what is on the phone, such as signing in. */
    fun notePhoneReplaced() {
        replaced.tryEmit(Unit)
    }

    /** Saves now, then whenever something changes, until she is signed out. */
    @OptIn(FlowPreview::class)
    fun start() {
        if (watching?.isActive == true) return
        watching = scope.launch {
            merge(db.invalidationTracker.createFlow(*SAVED_TABLES), preferences.data)
                .conflate()
                .debounce(quiet)
                .collect { save() }
        }
    }

    fun stop() {
        watching?.cancel()
        retry?.cancel()
        state.value = SaveStatus.Idle
    }

    /** Sends what has changed. True when nothing is left to send, or there is no account to send it to. */
    suspend fun save(): Boolean = mutex.withLock { guarded(isChecking = false) }

    /** [save], after asking whether the account has moved on. For when the app is opened. */
    suspend fun refresh(): Boolean = mutex.withLock { guarded(isChecking = true) }

    /** Keeps saving out of the way while [block] changes what is saved, or who it is saved to. */
    suspend fun <T> alone(block: suspend () -> T): T = mutex.withLock { block() }

    /** A save that fails in a way nothing expected, such as a full phone, shows as failed and doesn't close the app. */
    private suspend fun guarded(isChecking: Boolean): Boolean = try {
        attempt(isChecking, canRetry = true)
    } catch (cancellation: CancellationException) {
        state.value = SaveStatus.Idle
        throw cancellation
    } catch (_: Exception) {
        tryAgain(SaveStatus.Failed)
        false
    }

    private suspend fun attempt(isChecking: Boolean, canRetry: Boolean): Boolean {
        val current = account.current()
        val accountId = current.accountId
        if (!current.isSignedIn || accountId == null) return true
        var rows = rowsOf(accountId)
        val isUnanswered = db.onlineDao().savedRecords().any { row ->
            row.sentFingerprint != null && rows.any { it.id == row.collectionId && it.savedAt != null }
        }
        if (isChecking || isUnanswered) {
            val problem = catchUpIfBehind(accountId, isForced = isUnanswered)
            if (problem != null) return failed(problem)
            rows = rowsOf(accountId)
        }
        val seedsId = rows.firstOrNull { it.kind == SEEDS }?.id ?: newId()
        val settingsId = rows.firstOrNull { it.kind == SETTINGS }?.id ?: newId()
        var phone = records.read(seedsId, settingsId)
        // Nothing of hers yet, so no collections are made until there is.
        if (rows.isEmpty() && phone.records.all(::isUntouched)) return done(savedNow = false)

        var collections = withNewCollections(accountId, rows, phone)
        val incomplete = collections.filter { it.savedAt == null }
        if (incomplete.isNotEmpty()) {
            noteUnsaved()
            val problem = createCollections(incomplete)
            if (problem != null) return failed(problem)
            collections = rowsOf(accountId)
            phone = records.read(seedsId, settingsId)
        }
        val ids = collections.map { it.id }.toSet()
        val changes = recordChanges(phone.records, db.onlineDao().savedRecords().filter { it.collectionId in ids })
        if (changes.isEmpty() && incomplete.isEmpty()) return done(savedNow = false)

        noteUnsaved()
        state.value = SaveStatus.Saving
        val problem = send(changes, incomplete.map { it.id }.toSet())
        return when {
            problem == null -> done(savedNow = true)

            problem is AccountProblem.OldVersion && canRetry -> {
                val caughtUp = settleOutdated(accountId, problem.records, incomplete.map { it.id }.toSet())
                if (caughtUp != null) failed(caughtUp) else attempt(isChecking = false, canRetry = false)
            }

            else -> failed(problem)
        }
    }

    private suspend fun noteUnsaved() {
        account.pending(clock.now())
        saveLater()
    }

    private suspend fun rowsOf(accountId: String): List<OnlineCollectionEntity> =
        db.onlineDao().collections().filter { it.accountId == accountId }

    /**
     * Looks the account up, and catches up if it has moved on or [isForced]. A collection that has gone from the
     * account is sent again, and a phone that is no longer the one that saves stops.
     */
    private suspend fun catchUpIfBehind(accountId: String, isForced: Boolean): AccountProblem? {
        val found = when (val reply = session.call { client.account(it) }) {
            is AccountReply.Problem -> return reply.problem
            is AccountReply.Ok -> reply.value
        }
        found.activePhone?.takeUnless { it.isThisPhone }?.let { return AccountProblem.NotActive(it.model) }
        if (found.id != accountId) return AccountProblem.NoAccount
        val rows = rowsOf(accountId).associateBy { it.id }
        val listed = found.collections.map { it.id }.toSet()
        rows.values.filter { it.savedAt != null && it.id !in listed }.forEach { forget(it) }
        val isBehind = found.collections.any { it.lastChange > (rows[it.id]?.changeNumber ?: -1) }
        if (!isBehind && !isForced) return null
        val copy = when (val reply = catchUp.download(found)) {
            is AccountReply.Problem -> return reply.problem
            is AccountReply.Ok -> reply.value
        }
        return when (val reply = catchUp.apply(copy)) {
            is AccountReply.Problem -> reply.problem

            is AccountReply.Ok -> {
                replaced.tryEmit(Unit)
                null
            }
        }
    }

    /**
     * The server has something newer than this phone for [outdated]. In an upload that never finished only this phone
     * writes, so it is this phone's own unanswered save. Anything else means catching up.
     */
    private suspend fun settleOutdated(
        accountId: String,
        outdated: List<SavedChange>,
        incomplete: Set<String>,
    ): AccountProblem? {
        if (outdated.any { it.collectionId !in incomplete }) return catchUpIfBehind(accountId, isForced = true)
        val dao = db.onlineDao()
        val rows = dao.savedRecords().associateBy { it.collectionId to it.recordId }
        dao.putRecords(
            outdated.mapNotNull { rows[it.collectionId to it.recordId]?.copy(changeNumber = it.change) },
        )
        return null
    }

    /**
     * Makes each unfinished collection, or finds it there. The server throws one away after a week, and then
     * everything in it has to go again.
     */
    private suspend fun createCollections(incomplete: List<OnlineCollectionEntity>): AccountProblem? {
        for (collection in incomplete) {
            val reply = session.call {
                client.createCollection(it, collection.id, collection.kind, RecordFormat.VERSION)
            }
            when (reply) {
                is AccountReply.Problem -> return reply.problem
                is AccountReply.Ok -> if (reply.value < collection.changeNumber) forget(collection)
            }
        }
        return null
    }

    /** Forgets what was saved in [collection], so all of it is sent again. */
    private suspend fun forget(collection: OnlineCollectionEntity) {
        db.transaction {
            db.onlineDao().forgetRecordsIn(collection.id)
            db.onlineDao().put(listOf(collection.copy(changeNumber = 0, savedAt = null)))
        }
    }

    private suspend fun send(changes: List<RecordChange>, incomplete: Set<String>): AccountProblem? {
        for (batch in saveBatches(changes, incomplete, RecordFormat.VERSION)) {
            markSent(batch)
            val reply = session.call { client.save(it, batch.collections, batch.records) }
            when (reply) {
                is AccountReply.Problem -> {
                    // Only a lost connection or a failure leaves it unknown whether the server kept it.
                    val problem = reply.problem
                    if (problem != AccountProblem.Offline && problem != AccountProblem.Failed) unmark(batch)
                    return problem
                }

                is AccountReply.Ok -> confirm(batch, reply.value)
            }
        }
        return null
    }

    /** Writes down what is about to be sent, so an answer that never arrives is known about. */
    private suspend fun markSent(batch: SaveBatch) {
        val dao = db.onlineDao()
        db.transaction {
            val rows = dao.savedRecords().associateBy { it.collectionId to it.recordId }
            dao.putRecords(
                batch.records.map { record ->
                    val row = rows[record.collectionId to record.id]
                        ?: SavedRecordEntity(record.collectionId, record.id, record.kind, UNSENT_FINGERPRINT, 0)
                    row.copy(sentFingerprint = print(record))
                },
            )
        }
    }

    private suspend fun unmark(batch: SaveBatch) {
        val dao = db.onlineDao()
        db.transaction {
            val sent = batch.records.map { it.collectionId to it.id }.toSet()
            val rows = dao.savedRecords().filter { it.collectionId to it.recordId in sent }
            dao.putRecords(rows.map { it.copy(sentFingerprint = null) })
        }
    }

    /** Notes what the server now has. */
    private suspend fun confirm(batch: SaveBatch, saved: List<SavedChange>) {
        val numbers = saved.associate { (it.collectionId to it.recordId) to it.change }
        val dao = db.onlineDao()
        db.transaction {
            val kept = batch.records.map { record ->
                SavedRecordEntity(
                    collectionId = record.collectionId,
                    recordId = record.id,
                    kind = record.kind,
                    // A deletion is kept, since the server still holds its change number.
                    fingerprint = print(record),
                    changeNumber = numbers[record.collectionId to record.id] ?: record.base,
                )
            }
            dao.putRecords(kept)
            val named = batch.collections.associateBy { it.id }
            val sent = saved.groupBy { it.collectionId }.mapValues { (_, rows) -> rows.map { it.change }.toSet() }
            val at = clock.now().toString()
            dao.put(
                dao.collections().filter { it.id in named }.map { row ->
                    row.copy(
                        changeNumber = followedOn(row.changeNumber, sent[row.id].orEmpty()),
                        savedAt = if (row.savedAt != null || named.getValue(row.id).isComplete) at else null,
                    )
                },
            )
        }
    }

    /**
     * How far the phone has now seen. It moves past [seen] only through numbers that follow straight on: a gap is a
     * change made online that the phone doesn't have, so the next open catches up.
     */
    private fun followedOn(seen: Long, saved: Set<Long>): Long {
        var last = seen
        while (last + 1 in saved) last++
        return last
    }

    private fun print(record: RecordChange): String =
        record.contents?.let(RecordFormat::fingerprint) ?: DELETED_FINGERPRINT

    private suspend fun withNewCollections(
        accountId: String,
        rows: List<OnlineCollectionEntity>,
        phone: PhoneRecords,
    ): List<OnlineCollectionEntity> {
        val wanted = phone.records.associate { it.collectionId to GARDEN } +
            mapOf(phone.seedsId to SEEDS, phone.settingsId to SETTINGS)
        val known = rows.map { it.id }.toSet()
        val added = wanted.filterKeys { it !in known }.map { (id, kind) ->
            OnlineCollectionEntity(id, kind, accountId, changeNumber = 0, savedAt = null)
        }
        if (added.isNotEmpty()) db.onlineDao().put(added)
        return rows + added
    }

    private suspend fun done(savedNow: Boolean): Boolean {
        val at = clock.now()
        account.saved(if (savedNow) at else null)
        failures = 0
        retry?.cancel()
        state.value = SaveStatus.Idle
        return true
    }

    private suspend fun failed(problem: AccountProblem): Boolean {
        when (problem) {
            AccountProblem.Offline -> tryAgain(SaveStatus.Offline)

            AccountProblem.NewerFormat -> state.value = SaveStatus.UpdateNeeded

            AccountProblem.SignInRequired -> signOut(SignedOut.Expired)

            is AccountProblem.NotActive -> signOut(SignedOut.OtherPhone(problem.model))

            AccountProblem.NoAccount -> accountGone()

            is AccountProblem.OldVersion, AccountProblem.SignInAgain, AccountProblem.Failed ->
                tryAgain(SaveStatus.Failed)
        }
        return false
    }

    private suspend fun signOut(why: SignedOut) {
        account.signedOut(why)
        auth.signOut()
        stop()
    }

    /**
     * The account is gone. Her gardens stay on the phone, linked to nothing. If she asked for that from this phone and
     * the answer never came, the sign-in record is still to be removed, so she stays signed in to it until then.
     */
    private suspend fun accountGone() {
        if (account.current().isDeletionRequested) {
            forgetDeletedAccount(db, account)
        } else {
            forgetAccount(db, account)
            account.signedOut(SignedOut.AccountDeleted)
            auth.signOut()
        }
        stop()
    }

    private fun tryAgain(status: SaveStatus) {
        state.value = status
        retry?.cancel()
        val wait = RETRY_WAITS[failures.coerceAtMost(RETRY_WAITS.lastIndex)]
        failures++
        retry = scope.launch {
            delay(wait)
            save()
        }
    }

    private fun isUntouched(record: OnlineRecord): Boolean =
        record.kind == RecordKind.Settings.saved && record.contents == DEFAULT_SETTINGS

    @OptIn(ExperimentalUuidApi::class)
    private fun newId(): String = Uuid.random().toString()

    private companion object {
        val RETRY_WAITS = listOf(30.seconds, 2.minutes, 10.minutes)
        val DEFAULT_SETTINGS = Json.encodeToJsonElement(
            SettingsContents(isNotificationsOn = true, isSuggestionsOn = true, isHarvestBasketOn = true),
        ).jsonObject
    }
}
