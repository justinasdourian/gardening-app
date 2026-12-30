package com.gardeningapp.data.online

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.entity.OnlineCollectionEntity
import com.gardeningapp.data.entity.SavedRecordEntity
import com.gardeningapp.data.transaction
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

private const val GARDEN = "garden"
private const val SEEDS = "seeds"
private const val SETTINGS = "settings"

/**
 * Saves what has changed on the phone to her account, a few seconds after it changes. It compares every record with
 * what was last saved, so nothing is missed, and a save that stops partway is finished by the next one.
 */
class GardenSaver(
    private val db: GardenDatabase,
    private val preferences: DataStore<Preferences>,
    private val records: RecordStore,
    private val account: AccountStore,
    private val client: AccountClient,
    private val auth: SignIn,
    private val phoneId: suspend () -> String,
    private val scope: CoroutineScope,
    /** Asks the phone to save later, in case the app closes or there is no connection. */
    private val saveLater: () -> Unit,
    private val clock: Clock = Clock.System,
    private val quiet: Duration = 3.seconds,
) {
    private val mutex = Mutex()
    private val state = MutableStateFlow(SaveStatus.Idle)
    private var watching: Job? = null
    private var retry: Job? = null
    private var failures = 0

    val status: StateFlow<SaveStatus> = state.asStateFlow()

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
    suspend fun save(): Boolean = mutex.withLock { attempt(canRebase = true) }

    private suspend fun attempt(canRebase: Boolean): Boolean {
        val current = account.current()
        val accountId = current.accountId
        if (!current.isSignedIn || accountId == null) return true
        val rows = db.onlineDao().collections().filter { it.accountId == accountId }
        val seedsId = rows.firstOrNull { it.kind == SEEDS }?.id ?: newId()
        val settingsId = rows.firstOrNull { it.kind == SETTINGS }?.id ?: newId()
        val phone = records.read(seedsId, settingsId)
        // Nothing of hers yet, so no collections are made until there is.
        if (rows.isEmpty() && phone.records.all(::isUntouched)) return done(savedNow = false)

        val collections = withNewCollections(accountId, rows, phone)
        val ids = collections.map { it.id }.toSet()
        val changes = recordChanges(phone.records, db.onlineDao().savedRecords().filter { it.collectionId in ids })
        val incomplete = collections.filter { it.savedAt == null }
        if (changes.isEmpty() && incomplete.isEmpty()) return done(savedNow = false)

        account.pending(clock.now())
        saveLater()
        state.value = SaveStatus.Saving
        val problem = send(changes, incomplete)
        return when {
            problem == null -> done(savedNow = true)

            problem is AccountProblem.OldVersion && canRebase -> {
                rebase(problem.records, changes)
                attempt(canRebase = false)
            }

            else -> {
                failed(problem)
                false
            }
        }
    }

    private suspend fun send(changes: List<RecordChange>, incomplete: List<OnlineCollectionEntity>): AccountProblem? {
        val caller = when (val token = auth.token()) {
            is SignIn.Token.Current -> Caller(token.value, phoneId())
            SignIn.Token.Expired -> return AccountProblem.SignInRequired
            SignIn.Token.Offline -> return AccountProblem.Offline
        }
        for (collection in incomplete) {
            val reply = client.createCollection(caller, collection.id, collection.kind, RecordFormat.VERSION)
            if (reply is AccountReply.Problem) return reply.problem
        }
        for (batch in saveBatches(changes, incomplete.map { it.id }.toSet(), RecordFormat.VERSION)) {
            when (val reply = client.save(caller, batch.collections, batch.records)) {
                is AccountReply.Problem -> return reply.problem
                is AccountReply.Ok -> confirm(batch, reply.value)
            }
        }
        return null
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
                    fingerprint = record.contents?.let(RecordFormat::fingerprint) ?: DELETED_FINGERPRINT,
                    changeNumber = numbers[record.collectionId to record.id] ?: record.base,
                )
            }
            dao.putRecords(kept)
            val named = batch.collections.associateBy { it.id }
            val latest = saved.groupBy { it.collectionId }.mapValues { (_, rows) -> rows.maxOf { it.change } }
            val at = clock.now().toString()
            dao.put(
                dao.collections().filter { it.id in named }.map { row ->
                    row.copy(
                        changeNumber = maxOf(row.changeNumber, latest[row.id] ?: 0),
                        savedAt = if (row.savedAt != null || named.getValue(row.id).isComplete) at else null,
                    )
                },
            )
        }
    }

    /**
     * Only this phone writes, so a record that moved on online is a save whose answer never arrived. The phone's copy
     * is the main one, so it is sent again on top of what is there.
     */
    private suspend fun rebase(outdated: List<SavedChange>, changes: List<RecordChange>) {
        val dao = db.onlineDao()
        val sent = changes.associateBy { it.collectionId to it.id }
        dao.putRecords(
            outdated.mapNotNull {
                val record = sent[it.collectionId to it.recordId] ?: return@mapNotNull null
                // No fingerprint matches an empty one, so it is sent again.
                SavedRecordEntity(it.collectionId, it.recordId, record.kind, fingerprint = "", it.change)
            },
        )
    }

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

    private suspend fun failed(problem: AccountProblem) {
        when (problem) {
            AccountProblem.Offline -> tryAgain(SaveStatus.Offline)

            AccountProblem.NewerFormat -> state.value = SaveStatus.UpdateNeeded

            AccountProblem.SignInRequired, is AccountProblem.NotActive -> signOut()

            AccountProblem.NoAccount -> {
                account.forget()
                forgetSaved()
                signOut()
            }

            is AccountProblem.OldVersion, AccountProblem.Failed -> tryAgain(SaveStatus.Failed)
        }
    }

    private suspend fun signOut() {
        account.signedOut()
        auth.signOut()
        stop()
    }

    private suspend fun forgetSaved() {
        db.transaction {
            db.onlineDao().forgetRecords()
            db.onlineDao().forgetCollections()
        }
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
