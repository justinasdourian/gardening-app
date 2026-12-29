package com.gardeningapp.ui.reminders

import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.plusDays
import kotlinx.datetime.LocalDate

/** One reminder as a planting shows it: [date] is its current round, or null when it has no date yet. */
data class ReminderRow(val reminder: Reminder, val date: LocalDate?)

/** What the map tray says about a selected planting. */
sealed interface TrayReminder {
    /** A planned day has passed: did she plant it then? */
    data class Ask(val reminderId: Long, val plannedDate: LocalDate) : TrayReminder

    /** The next reminder in To do. [canFinish] says whether it is close enough to offer a button. */
    data class Next(val row: ReminderRow, val canFinish: Boolean) : TrayReminder
}

/** A tray's button appears this many days before a reminder's date. */
private const val FINISH_WITHIN_DAYS = 7L

/**
 * The planting's reminders, soonest first and finished ones last. Switched-off types are left out, except Harvest,
 * which keeps its date. Plant and Harvest go once they have been answered.
 */
fun plantingRows(planting: Planting, book: ReminderBook, today: LocalDate): List<ReminderRow> = book.of(planting.id)
    .filter { it.type == ReminderType.Harvest || ReminderSchedule.isOn(it, book.usual) }
    .filterNot { it.type == ReminderType.Plant && !planting.isPlanned }
    .filterNot { it.type == ReminderType.Harvest && planting.harvestStartedDate != null }
    .map { ReminderRow(it, ReminderSchedule.dueOn(it, planting, today)) }
    .sortedWith(compareBy({ it.reminder.isFinished }, { it.date == null }, { it.date }, { it.reminder.id }))

/** The harvest button leads from this many days before the harvest date. */
private const val HARVEST_DUE_WITHIN_DAYS = 7L

/**
 * Whether logging a harvest is the main thing to do with [planting]: she is harvesting it, or its Harvest reminder's
 * date in [rows] is within a week. A planned crop can't be harvested.
 */
fun isHarvestNear(planting: Planting, rows: List<ReminderRow>, today: LocalDate): Boolean {
    if (planting.isPlanned || !planting.isActive) return false
    if (planting.harvestStartedDate != null) return true
    val due = rows.firstOrNull { it.reminder.type == ReminderType.Harvest }?.date
    return due != null && due <= today.plusDays(HARVEST_DUE_WITHIN_DAYS)
}

/** How many reminders canceling the plan takes away. A Harvest reminder that is off or deleted isn't one. */
fun remindersLostByCanceling(planting: Planting, book: ReminderBook, today: LocalDate): Int =
    plantingRows(planting, book, today).count {
        it.reminder.type != ReminderType.Harvest ||
            (it.reminder.isReminding && ReminderSchedule.isOn(it.reminder, book.usual))
    }

fun trayReminder(planting: Planting, book: ReminderBook, today: LocalDate): TrayReminder? {
    val next = plantingRows(planting, book, today)
        .filter { ReminderSchedule.isListed(it.reminder, planting, book.usual, today) }
        .minWithOrNull(compareBy(nullsLast()) { it.date })
        ?: return null
    val date = next.date ?: return null
    if (planting.isPlanned && date < today) return TrayReminder.Ask(next.reminder.id, date)
    return TrayReminder.Next(next, canFinish = date <= today.plusDays(FINISH_WITHIN_DAYS))
}
