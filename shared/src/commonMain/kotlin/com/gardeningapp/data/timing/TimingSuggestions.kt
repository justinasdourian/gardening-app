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
import kotlinx.coroutines.flow.first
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

    /** Fills in a planting's dates, going online only if this phone hasn't had the answer before. */
    suspend fun suggest(plantingId: Long, today: LocalDate): SuggestionResult =
        scope.async { request(plantingId, today) }.await()

    /** The saved suggestion behind a planting's dates, or null when it has none. */
    suspend fun savedFor(plantingId: Long): TimingSuggestion? {
        val planting = activePlanting(plantingId) ?: return null
        val zone = planting.suggestedZone ?: return null
        return find(key(planting, SuggestionRules.zoneNumber(zone)))
    }

    /** Turns on the suggested Fertilize reminder of a planting while her usual timing has Fertilize off. */
    suspend fun addFertilize(plantingId: Long): GardenUndo = db.transaction {
        val row = requireNotNull(
            reminders.getForPlanting(plantingId).firstOrNull { it.type == ReminderType.Fertilize },
        ) { "Planting $plantingId has no Fertilize reminder" }
        ReminderChange(db).apply { update(row.toModel().copy(isKept = true, isDismissed = false)) }.toUndo()
    }

    private suspend fun request(plantingId: Long, today: LocalDate): SuggestionResult {
        val planting = activePlanting(plantingId) ?: return SuggestionResult.Gone
        val zone = zones.zone.first() ?: return SuggestionResult.NoZone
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
