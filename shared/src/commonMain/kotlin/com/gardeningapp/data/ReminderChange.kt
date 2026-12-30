package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.timing.SuggestionRules
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** Writes one action's changes and remembers what they replaced, so it can be undone. */
internal class ReminderChange(private val db: GardenDatabase) {
    private val before = mutableMapOf<Long, ReminderEntity>()
    private val added = mutableListOf<Long>()
    private val plantings = mutableMapOf<Long, PlantingChange>()
    private val addedSaved = mutableListOf<Long>()

    suspend fun update(reminder: Reminder) {
        val stored = remember(reminder.id)
        db.reminderDao().update(reminder.toEntity(stored.uid))
    }

    suspend fun insert(reminder: Reminder): Long = db.reminderDao().insert(reminder.toEntity(newUid())).also {
        added +=
            it
    }

    suspend fun delete(id: Long) {
        remember(id)
        db.reminderDao().delete(id)
    }

    suspend fun insert(saved: SavedReminderEntity): Long = db.reminderDao().insertSaved(saved).also { addedSaved += it }

    suspend fun update(planting: PlantingEntity) {
        val stored = requireNotNull(db.plantingDao().getById(planting.id)) { "No planting with id ${planting.id}" }
        val before = plantings[planting.id]?.before ?: stored.toState()
        plantings[planting.id] = PlantingChange(planting.id, before, planting.toState())
        db.plantingDao().update(planting)
    }

    /** Moves [planting]'s planted date and the reminders counted from it. Returns the planting as saved. */
    suspend fun movePlanted(planting: PlantingEntity, to: PlantingEntity): PlantingEntity {
        val days = planting.plantedDate.daysUntil(to.plantedDate)
        update(to)
        for (row in db.reminderDao().getForPlanting(planting.id)) {
            val moved = ReminderSchedule.shifted(row.toModel(), days)
            if (moved.toEntity(row.uid) != row) update(moved)
        }
        return to
    }

    /** Keeps suggested days that are already past from showing as late. */
    suspend fun passOver(plantingId: Long, today: LocalDate) {
        val planting = requireNotNull(db.plantingDao().getById(plantingId)) { "No planting with id $plantingId" }
        val usual = usualByType(db.reminderDao().getAllUsual())
        for (row in db.reminderDao().getForPlanting(plantingId)) {
            val passed = SuggestionRules.notLate(row.toModel(), planting.plantedDate, usual, today)
            if (passed.toEntity(row.uid) != row) update(passed)
        }
    }

    fun toUndo() = GardenUndo(
        reminders = before.values.toList(),
        addedReminderIds = added.toList(),
        plantings = plantings.values.toList(),
        addedSavedIds = addedSaved.toList(),
    )

    /** Returns the row as it is now, having kept how it was before the action first changed it. */
    private suspend fun remember(id: Long): ReminderEntity {
        val row = requireNotNull(db.reminderDao().getById(id)) { "No reminder with id $id" }
        if (id !in added && id !in before) before[id] = row
        return row
    }
}
