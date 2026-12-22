package com.gardeningapp.data

import androidx.room.withTransaction
import com.gardeningapp.data.entity.ReminderEntity
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What switching a type on or off did: how many reminders joined or left To do, and how to take it back. */
data class TypeSwitch(val count: Int, val undo: ReminderUndo)

/** Her usual timing for new plantings and her own list of custom reminders. */
class ReminderSettings(private val db: GardenDatabase) {
    private val reminders = db.reminderDao()

    /** Every built-in type's usual timing, with the app's default where she has none, updated live. */
    fun observeUsual(): Flow<Map<ReminderType, UsualReminder>> = reminders.observeUsual().map(::usualByType)

    fun observeSaved(): Flow<List<SavedReminder>> = reminders.observeSaved().map { rows -> rows.map { it.toModel() } }

    /** Turns a type on or off for every planting. Turning it off also drops the ones she added herself. */
    suspend fun setOn(type: ReminderType, isOn: Boolean, today: LocalDate): TypeSwitch = db.withTransaction {
        val row = reminders.getUsual(type)
        val rolled = if (isOn) rollForward(type, today) else emptyList()
        val rows = reminders.getOfType(type)
        val before = countListed(type, today)
        reminders.upsertUsual(current(type).copy(isOn = isOn).toEntity())
        val kept = rows.filter { !isOn && it.isKept }
        for (reminder in kept) reminders.update(reminder.copy(isKept = false))
        val changed = countListed(type, today) - before
        TypeSwitch(abs(changed), ReminderUndo(reminders = kept + rolled, usual = mapOf(type to row)))
    }

    /** Keeps rounds that passed while [type] was off out of Earlier. Returns the rows it changed, as they were. */
    private suspend fun rollForward(type: ReminderType, today: LocalDate): List<ReminderEntity> {
        val usual = usualByType(reminders.getAllUsual())
        return reminders.getActive()
            .filter { it.type == type && !ReminderSchedule.isOn(it.toModel(), usual) }
            .filter { row ->
                val rolled = ReminderSchedule.rolledForward(row.toModel(), today).toEntity()
                if (rolled != row) reminders.update(rolled)
                rolled != row
            }
    }

    /**
     * Sets the usual timing of a built-in type, for plantings made from now on. [days] is the notice for Plant and
     * Harvest, and at least 1 day after planting for Thin and Fertilize.
     */
    suspend fun setTiming(type: ReminderType, days: Int, everyDays: Int? = null) = db.withTransaction {
        val isNotice = type == ReminderType.Plant || type == ReminderType.Harvest
        require(days in (if (isNotice) 0 else 1)..MAX_DAYS) { "Days out of range" }
        require(everyDays == null || (!isNotice && everyDays in ReminderRepository.EVERY_DAYS)) { "Can't repeat so" }
        reminders.upsertUsual(current(type).copy(days = days, everyDays = everyDays).toEntity())
    }

    /** Puts every built-in type back to the app's defaults. */
    suspend fun reset() = reminders.deleteAllUsual()

    /** Renames or retimes a saved reminder. A new title reaches the reminders made from it. */
    suspend fun updateSaved(id: Long, title: String, days: Int, everyDays: Int?) = db.withTransaction {
        val saved = requireNotNull(reminders.getSaved(id)) { "No saved reminder with id $id" }
        require(days in 0..MAX_DAYS) { "Days out of range" }
        require(everyDays == null || everyDays in ReminderRepository.EVERY_DAYS) { "Can't repeat so" }
        val clean = cleanReminderTitle(title)
        reminders.updateSaved(saved.copy(title = clean, days = days, everyDays = everyDays))
        reminders.renameFromSaved(id, clean)
    }

    /** Takes a reminder off her list. Plantings that have it keep it. */
    suspend fun deleteSaved(id: Long): ReminderUndo = db.withTransaction {
        val saved = requireNotNull(reminders.getSaved(id)) { "No saved reminder with id $id" }
        val linked = reminders.getFromSaved(id)
        reminders.deleteSaved(id)
        ReminderUndo(reminders = linked, saved = listOf(saved))
    }

    private suspend fun current(type: ReminderType): UsualReminder =
        reminders.getUsual(type)?.toModel() ?: UsualReminder.default(type)

    private suspend fun countListed(type: ReminderType, today: LocalDate): Int {
        val usual = usualByType(reminders.getAllUsual())
        return reminders.getActive().filter { it.type == type }.count { row ->
            val planting = requireNotNull(db.plantingDao().getById(row.plantingId)) { "No planting" }
            ReminderSchedule.isListed(row.toModel(), planting.toSchedulePlanting(), usual, today)
        }
    }

    companion object {
        const val MAX_DAYS = 999
    }
}
