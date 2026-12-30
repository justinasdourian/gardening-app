package com.gardeningapp.ui.todo

import androidx.compose.runtime.Composable
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.bed_in_garden
import com.gardeningapp.shared.resources.todo_group_more
import com.gardeningapp.shared.resources.todo_group_title
import com.gardeningapp.shared.resources.todo_group_title_custom
import com.gardeningapp.shared.resources.todo_group_title_plant
import com.gardeningapp.shared.resources.todo_group_two
import com.gardeningapp.shared.resources.todo_row_may_be_ready
import com.gardeningapp.shared.resources.todo_row_place
import com.gardeningapp.shared.resources.todo_row_repeats
import com.gardeningapp.ui.planting.displayName
import com.gardeningapp.ui.reminders.everyInline
import com.gardeningapp.ui.reminders.reminderTitle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The reminder's name, or for a group the action and how many it covers: "Thin 2 plantings". */
@Composable
fun lineTitle(line: TodoLine): String {
    val title = reminderTitle(line.entries.first().reminder)
    if (!line.isGroup) return title
    val count = line.plantingCount
    return when (line.type) {
        ReminderType.Plant -> pluralStringResource(Res.plurals.todo_group_title_plant, count, count)
        ReminderType.Custom -> pluralStringResource(Res.plurals.todo_group_title_custom, count, title, count)
        else -> pluralStringResource(Res.plurals.todo_group_title, count, title, count)
    }
}

/** Where it is, or for a group what it covers, naming each crop once. */
@Composable
fun lineSubtitle(line: TodoLine): String {
    val first = line.entries.first()
    val garden = first.gardenName
    var text = if (line.isGroup) {
        val names = groupNames(line.entries.map { it.planting.displayName }.distinct())
        garden?.let { stringResource(Res.string.todo_row_place, names, it) } ?: names
    } else {
        val bed = garden?.let { stringResource(Res.string.bed_in_garden, first.bedName, it) } ?: first.bedName
        stringResource(Res.string.todo_row_place, first.planting.displayName, bed)
    }
    if (line.type == ReminderType.Harvest) text = stringResource(Res.string.todo_row_may_be_ready, text)
    val every = first.reminder.everyDays
    if (line.isLater && every != null) text = stringResource(Res.string.todo_row_repeats, text, everyInline(every))
    return text
}

@Composable
private fun groupNames(names: List<String>): String = when (names.size) {
    1 -> names[0]
    2 -> stringResource(Res.string.todo_group_two, names[0], names[1])
    else -> pluralStringResource(Res.plurals.todo_group_more, names.size - 1, names[0], names.size - 1)
}
