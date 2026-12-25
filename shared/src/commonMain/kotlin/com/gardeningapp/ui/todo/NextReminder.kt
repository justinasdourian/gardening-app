package com.gardeningapp.ui.todo

import kotlinx.datetime.LocalDate

/**
 * What the bar over the garden says: the next reminder from today on, how many fall this week, and how many plantings
 * share its action and day.
 */
data class NextReminder(val entry: TodoEntry, val thisWeek: Int, val isThisWeek: Boolean, val plantingCount: Int)

/** Null when nothing is left from today on. */
fun nextReminder(entries: List<TodoEntry>, today: LocalDate, weekEnd: LocalDate): NextReminder? {
    val upcoming = entries.filter { it.date >= today }
    val line = todoLines(upcoming).firstOrNull() ?: return null
    return NextReminder(
        entry = line.entries.first(),
        thisWeek = upcoming.count { it.date <= weekEnd },
        isThisWeek = line.date <= weekEnd,
        plantingCount = line.plantingCount,
    )
}
