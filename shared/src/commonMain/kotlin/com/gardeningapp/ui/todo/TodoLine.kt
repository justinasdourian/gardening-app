package com.gardeningapp.ui.todo

import com.gardeningapp.data.ReminderType
import kotlinx.datetime.LocalDate

/**
 * One line of To do: the same action on the same day. It is a group once it covers 2 plantings, and a single reminder
 * otherwise.
 */
data class TodoLine(val entries: List<TodoEntry>) {
    private val first: TodoEntry get() = entries.first()

    val type: ReminderType get() = first.reminder.type
    val date: LocalDate get() = first.date
    val isLater: Boolean get() = first.isLater
    val isGroup: Boolean get() = plantingCount > 1
    val plantingCount: Int get() = entries.distinctBy { it.planting.id }.size

    /** What identifies this line while the list changes around it. */
    val key: String
        get() = if (isGroup) {
            "g|$type|${first.reminder.title.orEmpty()}|$date|${first.gardenId}"
        } else {
            "r|${first.reminder.id}|$date"
        }
}
