package com.gardeningapp.ui.todo

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.gardeningapp.R
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.planting.displayName
import com.gardeningapp.ui.reminders.everyInline
import com.gardeningapp.ui.reminders.reminderTitle

/** The reminder's name, or for a group the action and how many it covers: "Thin 2 plantings". */
@Composable
fun lineTitle(line: TodoLine): String {
    val title = reminderTitle(line.entries.first().reminder)
    if (!line.isGroup) return title
    val count = line.plantingCount
    return when (line.type) {
        ReminderType.Plant -> pluralStringResource(R.plurals.todo_group_title_plant, count, count)
        ReminderType.Custom -> pluralStringResource(R.plurals.todo_group_title_custom, count, title, count)
        else -> pluralStringResource(R.plurals.todo_group_title, count, title, count)
    }
}

/** Where it is, or for a group what it covers, naming each crop once. */
@Composable
fun lineSubtitle(line: TodoLine): String {
    val first = line.entries.first()
    var text = if (line.isGroup) {
        groupNames(line.entries.map { it.planting.displayName }.distinct())
    } else {
        stringResource(R.string.todo_row_place, first.planting.displayName, first.bedName)
    }
    if (line.type == ReminderType.Harvest) text = stringResource(R.string.todo_row_may_be_ready, text)
    val every = first.reminder.everyDays
    if (line.isLater && every != null) text = stringResource(R.string.todo_row_repeats, text, everyInline(every))
    return text
}

@Composable
private fun groupNames(names: List<String>): String = when (names.size) {
    1 -> names[0]
    2 -> stringResource(R.string.todo_group_two, names[0], names[1])
    else -> pluralStringResource(R.plurals.todo_group_more, names.size - 1, names[0], names.size - 1)
}
