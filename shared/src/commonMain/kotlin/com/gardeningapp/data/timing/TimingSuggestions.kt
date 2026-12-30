package com.gardeningapp.data.timing

import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenUndo
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderChange
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.entity.TimingSuggestionEntity
import com.gardeningapp.data.toModel
import com.gardeningapp.data.transaction
import com.gardeningapp.data.usualByType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

/**
 * The screens' way to timing suggestions: the saved answers, the request and saving the dates. A request runs in
 * [scope], so it finishes and saves even if she leaves the screen.
 */
class TimingSuggestions(
    private val db: GardenDatabase,
    val zones: ZoneSettings,
    private val client: TimingClient,
    private val scope: CoroutineScope,
) {
    private val suggestions = db.timingSuggestionDao()
    private val reminders = db.reminderDao()
    private val plantings = db.plantingDao()

    private val _requests = MutableStateFlow<Map<Long, SuggestionRequest>>(emptyMap())

    /** By planting id. It outlives the screens, so a request she walked away from still shows as loading. */
    val requests: StateFlow<Map<Long, SuggestionRequest>> = _requests.asStateFlow()

    /**
     * Fills in a planting's dates, going online only if this phone hasn't had the answer before. While one request is
     * out for a planting, another changes nothing.
     */
    suspend fun suggest(plantingId: Long, today: LocalDate): SuggestionResult = scope.async {
        if (!markLoading(plantingId)) return@async SuggestionResult.Gone
        var failed: SuggestionRequest.Failed? = null
        try {
            val asked = activePlanting(plantingId)
            val result = request(plantingId, today)
            if (result is SuggestionResult.Failed && asked != null) {
                failed = SuggestionRequest.Failed(result.error, asked.cropName, asked.variety, asked.sowing)
            }
            result
        } finally {
            _requests.update { all -> failed?.let { all + (plantingId to it) } ?: (all - plantingId) }
        }
    }.await()

    /** Drops why the last request failed, once she has closed the planting it was shown on. */
    fun forgetFailure(plantingId: Long) {
        _requests.update { if (it[plantingId] is SuggestionRequest.Failed) it - plantingId else it }
    }

    /** The saved suggestion behind a planting's dates, or null when it has none. */
    suspend fun savedFor(plantingId: Long): TimingSuggestion? {
        val planting = activePlanting(plantingId) ?: return null
        val zone = planting.suggestedZone ?: return null
        return find(key(planting, SuggestionRules.zoneNumber(zone)))
    }

    /**
     * Turns on the suggested Fertilize reminder of a planting while her usual timing has Fertilize off. A day already
     * past still doesn't show as late.
     */
    suspend fun addFertilize(plantingId: Long, today: LocalDate): GardenUndo = db.transaction {
        val row = requireNotNull(
            reminders.getForPlanting(plantingId).firstOrNull { it.type == ReminderType.Fertilize },
        ) { "Planting $plantingId has no Fertilize reminder" }
        val plantedDate = requireNotNull(activePlanting(plantingId)) { "Planting $plantingId has left" }.plantedDate
        val added = SuggestionRules.notLate(
            row.toModel().copy(isKept = true, isDismissed = false),
            plantedDate,
            usualByType(reminders.getAllUsual()),
            today,
        )
        ReminderChange(db).apply { update(added) }.toUndo()
    }

    private fun markLoading(plantingId: Long): Boolean {
        while (true) {
            val before = _requests.value
            if (before[plantingId] == SuggestionRequest.Loading) return false
            if (_requests.compareAndSet(before, before + (plantingId to SuggestionRequest.Loading))) return true
        }
    }

    private suspend fun request(plantingId: Long, today: LocalDate): SuggestionResult {
        val planting = activePlanting(plantingId) ?: return SuggestionResult.Gone
        val zone = zones.zoneOfBed(planting.bedId) ?: return SuggestionResult.NoZone
        val key = key(planting, SuggestionRules.zoneNumber(zone))
        val suggestion = find(key) ?: when (val reply = ask(planting, key.zone)) {
            is TimingReply.Failed -> return SuggestionResult.Failed(reply.error)
            is TimingReply.Found -> reply.suggestion.also { save(key, it) }
        }
        return db.transaction { fill(plantingId, key, zone, suggestion, today) }
    }

    private suspend fun ask(planting: Planting, zone: Int): TimingReply = client.ask(
        TimingQuestion(planting.cropName, planting.variety, planting.sowing, zone),
        zones.phoneId(),
    )

    /** Checks the planting again, as it may have changed while the request was out. */
    private suspend fun fill(
        plantingId: Long,
        key: SuggestionKey,
        zone: String,
        suggestion: TimingSuggestion,
        today: LocalDate,
    ): SuggestionResult {
        val planting = activePlanting(plantingId)
        if (planting == null || key(planting, key.zone) != key) return SuggestionResult.Gone
        val usual = usualByType(reminders.getAllUsual())
        val change = ReminderChange(db)
        for (row in reminders.getForPlanting(plantingId)) {
            val before = row.toModel()
            val after = SuggestionRules.apply(before, suggestion, planting, usual, today)
            if (after == null) {
                change.delete(row.id)
            } else if (after != before) {
                change.update(after)
            }
        }
        val stored = requireNotNull(plantings.getById(plantingId)) { "No planting with id $plantingId" }
        change.update(stored.copy(suggestedZone = zone))
        return SuggestionResult.Added(change.toUndo())
    }

    private suspend fun activePlanting(id: Long): Planting? =
        plantings.getWithCropName(id)?.toModel()?.takeIf { it.isActive }

    private fun key(planting: Planting, zone: Int) =
        SuggestionRules.key(planting.cropName, planting.variety, planting.sowing, zone)

    private suspend fun find(key: SuggestionKey): TimingSuggestion? =
        suggestions.find(key.crop, key.variety, key.sowing, key.zone)?.toModel()

    private suspend fun save(key: SuggestionKey, suggestion: TimingSuggestion) = suggestions.upsert(
        TimingSuggestionEntity(
            crop = key.crop,
            variety = key.variety,
            sowing = key.sowing,
            zone = key.zone,
            daysToHarvest = suggestion.daysToHarvest,
            thinAtDays = suggestion.thinAtDays,
            fertilizeStartDays = suggestion.fertilizeStartDays,
            fertilizeEveryDays = suggestion.fertilizeEveryDays,
        ),
    )
}
