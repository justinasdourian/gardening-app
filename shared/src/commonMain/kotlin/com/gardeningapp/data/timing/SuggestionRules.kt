package com.gardeningapp.data.timing

import com.gardeningapp.data.CropNames
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.data.plusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** How a timing suggestion changes a planting's reminders. See docs/decisions/suggestions.md. */
object SuggestionRules {
    /** The number in a zone such as "7b", which is what suggestions are asked and saved by. */
    fun zoneNumber(zone: String): Int = zone.takeWhile(Char::isDigit).toInt()

    internal fun key(crop: String, variety: String?, sowing: Sowing, zone: Int) =
        SuggestionKey(CropNames.key(crop), CropNames.key(variety.orEmpty()), sowing, zone)

    /**
     * Whether she changed [reminder]'s date or repeat, or finished a round of it. A repeat that only moved on to a later
     * round is still as it was. [suggestion] is the one a [ReminderSource.Suggested] reminder came from, if known.
     */
    fun isHers(
        reminder: Reminder,
        plantedDate: LocalDate,
        usual: Map<ReminderType, UsualReminder>,
        suggestion: TimingSuggestion?,
    ): Boolean {
        if (reminder.firstDoneDate != null || reminder.untilDate != null) return true
        if (reminder.source == ReminderSource.Her) return true
        val every = reminder.everyDays
        val isRepeatKnown = reminder.source != ReminderSource.Suggested || suggestion != null
        val expected = when {
            reminder.type != ReminderType.Fertilize -> null
            reminder.source == ReminderSource.Suggested -> suggestion?.fertilizeEveryDays
            else -> usual[reminder.type]?.everyDays
        }
        if (isRepeatKnown && every != expected) return true
        val due = reminder.dueDate ?: return false
        val start = reminder.startingDays ?: return true
        val moved = plantedDate.daysUntil(due) - start
        return if (every == null) moved != 0 else moved < 0 || moved % every != 0
    }

    /**
     * [reminder] with [suggestion] applied, or null when the suggestion says an untouched one isn't needed. A harvest
     * date is only filled when empty, and Thin and Fertilize only change while they aren't hers.
     */
    fun apply(
        reminder: Reminder,
        suggestion: TimingSuggestion,
        planting: Planting,
        usual: Map<ReminderType, UsualReminder>,
        today: LocalDate,
    ): Reminder? {
        fun dated(days: Int, every: Int?): Reminder {
            val dated = reminder.copy(
                dueDate = planting.plantedDate.plusDays(days),
                startingDays = days,
                everyDays = every,
                source = ReminderSource.Suggested,
                isFinished = false,
                isDismissed = false,
            )
            return if (planting.isPlanned) dated else notLate(dated, planting.plantedDate, usual, today)
        }
        val isHers = isHers(reminder, planting.plantedDate, usual, suggestion)
        return when (reminder.type) {
            ReminderType.Harvest -> {
                val isEmpty = reminder.dueDate == null && reminder.firstDoneDate == null
                val isHarvesting = planting.harvestStartedDate != null
                if (isEmpty && !isHarvesting) dated(suggestion.daysToHarvest, null) else reminder
            }

            ReminderType.Thin -> when {
                isHers -> reminder
                else -> suggestion.thinAtDays?.let { dated(it, null) }
            }

            ReminderType.Fertilize -> when {
                isHers -> reminder
                else -> suggestion.fertilizeStartDays?.let { dated(it, suggestion.fertilizeEveryDays) }
            }

            ReminderType.Plant, ReminderType.Custom -> reminder
        }
    }

    /**
     * A suggested day already past never shows as late: a repeat moves to its next round and anything else leaves To do,
     * keeping its date. Other reminders, and any that are hers, come back as they are.
     */
    fun notLate(
        reminder: Reminder,
        plantedDate: LocalDate,
        usual: Map<ReminderType, UsualReminder>,
        today: LocalDate,
    ): Reminder {
        val due = reminder.dueDate
        val isUntouched = reminder.source == ReminderSource.Suggested &&
            !isHers(reminder, plantedDate, usual, suggestion = null)
        if (!isUntouched || due == null || due >= today || reminder.isFinished) return reminder
        return if (reminder.everyDays == null) {
            reminder.copy(isDismissed = true)
        } else {
            ReminderSchedule.rolledForward(reminder, today)
        }
    }

    /** A suggested reminder she hasn't touched, back to having no suggestion. */
    fun withoutSuggestion(
        reminder: Reminder,
        plantedDate: LocalDate,
        usual: Map<ReminderType, UsualReminder>,
    ): Reminder = if (reminder.type == ReminderType.Harvest) {
        reminder.copy(dueDate = null, startingDays = null, source = ReminderSource.Usual, isDismissed = false)
    } else {
        ReminderSchedule.create(reminder.plantingId, plantedDate, usual.getValue(reminder.type), null)
            .copy(id = reminder.id)
    }
}
