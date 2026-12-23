package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Keeps a planting's reminders in step with the planting and its packet. Call it inside the transaction that changes
 * them.
 */
internal class PlantingReminders(db: GardenDatabase) {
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
        shift(after.id, ChronoUnit.DAYS.between(before.plantedDate, after.plantedDate))
        dropOrAddTypes(before, after)
        if (before.seedPacketId != after.seedPacketId) followPacket(after)
    }

    /** A restored planting's packet may have new days. Returns the reminder rows that changed, as they were. */
    suspend fun onRestored(planting: PlantingEntity): List<ReminderEntity> {
        val before = reminders.getForPlanting(planting.id)
        followPacket(planting)
        return before - reminders.getForPlanting(planting.id).toSet()
    }

    /** Follows new days to maturity on [packetId], for every planting still in its bed. */
    suspend fun onPacketChanged(packetId: Long) {
        for (planting in plantings.getActiveFromPacket(packetId)) followPacket(planting)
    }

    /** Moves the reminders counted from the planted date by [days]. */
    suspend fun shift(plantingId: Long, days: Long) {
        for (row in reminders.getForPlanting(plantingId)) {
            val moved = ReminderSchedule.shifted(row.toModel(), days).toEntity()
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
            reminders.insert(reminder.toEntity())
        }
    }

    private suspend fun followPacket(planting: PlantingEntity) {
        val row = reminders.getForPlanting(planting.id).firstOrNull { it.type == ReminderType.Harvest } ?: return
        val days = packetDays(planting.seedPacketId)
        reminders.update(ReminderSchedule.withPacketDays(row.toModel(), planting.plantedDate, days).toEntity())
    }

    private suspend fun packetDays(packetId: Long?): Int? = packetId?.let { packets.getById(it)?.daysToMaturityMin }
}
