package com.gardeningapp.ui.todo

import com.gardeningapp.data.Bed
import com.gardeningapp.data.Garden
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.plusDays
import com.gardeningapp.data.plusWeeks
import com.gardeningapp.ui.reminders.ReminderBook
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.yearMonth

private const val DAYS_IN_WEEK = 7

/** The reminders To do lists today, soonest first. [bedNames] is by bed id. */
fun listedEntries(
    plantings: List<Planting>,
    bedNames: Map<Long, String>,
    book: ReminderBook,
    today: LocalDate,
): List<TodoEntry> = plantings.flatMap { planting ->
    book.of(planting.id)
        .filter { ReminderSchedule.isListed(it, planting, book.usual, today) }
        .mapNotNull { reminder ->
            ReminderSchedule.dueOn(reminder, planting, today)?.let { due ->
                TodoEntry(reminder, planting, bedNames[planting.bedId].orEmpty(), due)
            }
        }
}.sortedWith(compareBy({ it.date }, { it.reminder.id }))

/** Each entry with its garden, named after the [gardens] given, which is none when there is no need to say. */
fun List<TodoEntry>.inGardens(beds: List<Bed>, gardens: List<Garden>): List<TodoEntry> {
    val gardenOfBed = beds.associate { it.id to it.gardenId }
    val names = gardens.associate { it.id to it.name }
    return map {
        val gardenId = gardenOfBed[it.planting.bedId] ?: 0
        it.copy(gardenId = gardenId, gardenName = names[gardenId])
    }
}

/** The same action on the same day is one line from 2 plantings up. Keeps the order of [entries]. */
fun todoLines(entries: List<TodoEntry>): List<TodoLine> = entries
    .groupBy { listOf(it.reminder.type, it.reminder.title, it.date, it.isLater, it.gardenId) }
    .values
    .flatMap { same ->
        val isGroup = same.distinctBy { it.planting.id }.size > 1
        if (isGroup) listOf(TodoLine(same)) else same.map { TodoLine(listOf(it)) }
    }

/** The last day of the week that [today] is in, for a week starting on [firstDay]. */
fun weekEnd(today: LocalDate, firstDay: DayOfWeek): LocalDate {
    val daysLeft = (firstDay.isoDayNumber - today.dayOfWeek.isoDayNumber - 1 + 2 * DAYS_IN_WEEK) % DAYS_IN_WEEK
    return today.plusDays(daysLeft)
}

/** The list's sections: Today, then Earlier, then what is coming, week by week and month by month. */
fun todoSections(entries: List<TodoEntry>, today: LocalDate, firstDay: DayOfWeek): List<TodoSection> {
    val ordered = entries.filter { it.date == today } + entries.filter { it.date != today }
    return ordered.groupBy { heading(it.date, today, weekEnd(today, firstDay)) }
        .map { (heading, inSection) -> TodoSection(heading, todoLines(inSection)) }
}

private fun heading(date: LocalDate, today: LocalDate, weekEnd: LocalDate): TodoHeading = when {
    date < today -> TodoHeading.Earlier
    date == today -> TodoHeading.Today
    date <= weekEnd -> TodoHeading.ThisWeek
    date <= weekEnd.plusWeeks(1) -> TodoHeading.NextWeek
    date.yearMonth == today.yearMonth -> TodoHeading.LaterThisMonth(date.month)
    date.year > today.year -> TodoHeading.Year(date.year)
    else -> TodoHeading.LaterMonth(date.month)
}

/**
 * Every reminder that falls in [month] or before it: the current round of each, then the later rounds of a repeat up to
 * the end of [month].
 */
fun calendarEntries(entries: List<TodoEntry>, month: YearMonth): Map<LocalDate, List<TodoEntry>> {
    val end = month.lastDay
    return entries.flatMap { entry -> rounds(entry, end) }
        .sortedWith(compareBy({ it.isLater }, { it.reminder.id }))
        .groupBy { it.date }
}

private fun rounds(entry: TodoEntry, end: LocalDate): List<TodoEntry> {
    val every = entry.reminder.everyDays ?: return listOf(entry)
    val last = entry.reminder.untilDate?.let { minOf(it, end) } ?: end
    val later = generateSequence(entry.date.plusDays(every)) { it.plusDays(every) }
        .takeWhile { it <= last }
        .map { entry.copy(date = it, isLater = true) }
    return listOf(entry) + later
}
