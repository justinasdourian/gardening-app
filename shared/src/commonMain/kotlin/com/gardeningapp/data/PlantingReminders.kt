package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.timing.SuggestionRules
import com.gardeningapp.data.timing.TimingSuggestion
import com.gardeningapp.data.timing.toModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * Keeps a planting's reminders in step with the planting and its packet. Call it inside the transaction that changes
 * them.
 */
internal class PlantingReminders(db: GardenDatabase) {
    private val suggestions = db.timingSuggestionDao()
    private val crops = db.cropDao()
    private val reminders = db.reminderDao()
    private val plantings = db.plantingDao()
    private val packets = db.seedPacketDao()

    /** Makes the reminders of a planting that was just added. */
    suspend fun onPlanted(planting: PlantingEntity) {
        addBuiltIns(planting, ReminderSchedule.typesFor(planting.isPlanned, planting.sowing))
    }

    /**
     * Follows an edit: a moved planted date, a change of sowing or planned state, or another packet. Reminders she
     * deleted don't come back.
     */
    suspend fun onUpdated(before: PlantingEntity, after: PlantingEntity) {
        shift(after.id, before.plantedDate.daysUntil(after.plantedDate))
        dropOrAddTypes(before, after)
        if (before.suggestedZone != null && after.suggestedZone == null) dropSuggestion(before, after)
        if (before.seedPacketId != after.seedPacketId) followPacket(after)
    }

    /** Keeps suggested days that are already past from showing as late, after the planted date changed. */
    suspend fun passOver(plantingId: Long, today: LocalDate) {
        val plantedDate = requireNotNull(plantings.getById(plantingId)) {
            "No planting with id $plantingId"
        }.plantedDate
        val usual = usualByType(reminders.getAllUsual())
        for (row in reminders.getForPlanting(plantingId)) {
            val passed = SuggestionRules.notLate(row.toModel(), plantedDate, usual, today).toEntity(row.uid)
            if (passed != row) reminders.update(passed)
        }
    }

    /**
     * The crop, variety or sowing changed: suggested dates she hasn't touched go, Thin and Fertilize return to her
     * usual timing, and a type the suggestion removed comes back.
     */
    private suspend fun dropSuggestion(before: PlantingEntity, after: PlantingEntity) {
        val old = savedSuggestion(before)
        val usual = usualByType(reminders.getAllUsual())
        val rows = reminders.getForPlanting(after.id)
        for (row in rows) {
            val reminder = row.toModel()
            if (reminder.source != ReminderSource.Suggested) continue
            if (SuggestionRules.isHers(reminder, after.plantedDate, usual, old)) continue
            reminders.update(SuggestionRules.withoutSuggestion(reminder, after.plantedDate, usual).toEntity(row.uid))
        }
        if (old == null) return
        // A type she deleted herself had suggested days, so only the ones the suggestion had none for return.
        val removed = listOfNotNull(
            ReminderType.Thin.takeIf { old.thinAtDays == null },
            ReminderType.Fertilize.takeIf { old.fertilizeStartDays == null },
        )
        val had = ReminderSchedule.typesFor(before.isPlanned, before.sowing)
        val has = reminders.getForPlanting(after.id).map { it.type }
        val fits = ReminderSchedule.typesFor(after.isPlanned, after.sowing)
        addBuiltIns(after, removed.filter { it in had && it in fits && it !in has })
    }

    /** A restored planting's packet may have new days. Returns the reminder rows that changed, as they were. */
    suspend fun onRestored(planting: PlantingEntity): List<ReminderEntity> {
        val before = reminders.getForPlanting(planting.id)
        followPacket(planting)
        return before - reminders.getForPlanting(planting.id).toSet()
    }

    /** Follows new days to maturity on [packetId], for every planting still in its bed. */
    suspend fun onPacketChanged(packetId: Long, today: LocalDate) {
        for (planting in plantings.getActiveFromPacket(packetId)) {
            followPacket(planting)
            if (!planting.isPlanned) passOver(planting.id, today)
        }
    }

    /** Moves the reminders counted from the planted date by [days]. */
    suspend fun shift(plantingId: Long, days: Int) {
        for (row in reminders.getForPlanting(plantingId)) {
            val moved = ReminderSchedule.shifted(row.toModel(), days).toEntity(row.uid)
            if (moved != row) reminders.update(moved)
        }
    }

    private suspend fun dropOrAddTypes(before: PlantingEntity, after: PlantingEntity) {
        val was = ReminderSchedule.typesFor(before.isPlanned, before.sowing)
        val now = ReminderSchedule.typesFor(after.isPlanned, after.sowing)
        val rows = reminders.getForPlanting(after.id)
        // A plant that was set out has nothing to thin, unless she added Thin herself or already did it.
        rows.filter { it.type == ReminderType.Thin && ReminderType.Thin in was && ReminderType.Thin !in now }
            .filter { !it.isKept && it.firstDoneDate == null }
            .forEach { reminders.delete(it.id) }
        addBuiltIns(after, (now - was.toSet()).filter { type -> rows.none { it.type == type } })
    }

    private suspend fun addBuiltIns(planting: PlantingEntity, types: List<ReminderType>) {
        if (types.isEmpty()) return
        val usual = usualByType(reminders.getAllUsual())
        val days = packetDays(planting.seedPacketId)
        for (type in types) {
            val reminder = ReminderSchedule.create(planting.id, planting.plantedDate, usual.getValue(type), days)
            reminders.insert(reminder.toEntity(newUid()))
        }
    }

    private suspend fun followPacket(planting: PlantingEntity) {
        val row = reminders.getForPlanting(planting.id).firstOrNull { it.type == ReminderType.Harvest } ?: return
        val days = packetDays(planting.seedPacketId)
        val followed = ReminderSchedule.withPacketDays(row.toModel(), planting.plantedDate, days)
        reminders.update(orSuggested(followed, planting).toEntity(row.uid))
    }

    /**
     * A suggestion that left the packet's harvest date alone still has one to give once the packet's is gone.
     * Without this she would see no date and have no way to ask for one.
     */
    private suspend fun orSuggested(harvest: Reminder, planting: PlantingEntity): Reminder {
        if (harvest.dueDate != null || planting.suggestedZone == null) return harvest
        val days = savedSuggestion(planting)?.daysToHarvest ?: return harvest
        return harvest.copy(
            dueDate = planting.plantedDate.plusDays(days),
            startingDays = days,
            source = ReminderSource.Suggested,
        )
    }

    private suspend fun savedSuggestion(planting: PlantingEntity): TimingSuggestion? {
        val zone = SuggestionRules.zoneNumber(requireNotNull(planting.suggestedZone) { "No suggestion" })
        val crop = requireNotNull(crops.getById(planting.cropId)) { "No crop with id ${planting.cropId}" }
        val key = SuggestionRules.key(crop.name, planting.variety, planting.sowing, zone)
        return suggestions.find(key.crop, key.variety, key.sowing, key.zone)?.toModel()
    }

    private suspend fun packetDays(packetId: Long?): Int? = packetId?.let { packets.getById(it)?.daysToMaturityMin }
}
