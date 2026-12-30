package com.gardeningapp.ui.yard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_todo_bar_line
import com.gardeningapp.shared.resources.a11y_todo_bar_next
import com.gardeningapp.shared.resources.a11y_todo_bar_open
import com.gardeningapp.shared.resources.a11y_todo_bar_this_week
import com.gardeningapp.shared.resources.date_today
import com.gardeningapp.shared.resources.next_reminder_in_garden
import com.gardeningapp.shared.resources.todo_bar_action
import com.gardeningapp.shared.resources.todo_bar_action_custom
import com.gardeningapp.shared.resources.todo_bar_line
import com.gardeningapp.shared.resources.todo_bar_may_be_ready
import com.gardeningapp.shared.resources.todo_bar_next
import com.gardeningapp.shared.resources.todo_bar_this_week
import com.gardeningapp.shared.resources.todo_group_title
import com.gardeningapp.shared.resources.todo_group_title_custom
import com.gardeningapp.shared.resources.todo_group_title_plant
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.firstDayOfWeek
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.components.toShortName
import com.gardeningapp.ui.planting.displayName
import com.gardeningapp.ui.reminders.reminderTitle
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import com.gardeningapp.ui.todo.NextReminder
import com.gardeningapp.ui.todo.TodoPreviewData
import com.gardeningapp.ui.todo.inGardens
import com.gardeningapp.ui.todo.listedEntries
import com.gardeningapp.ui.todo.nextReminder
import com.gardeningapp.ui.todo.weekEnd
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val CropIconSize = 32.dp
private const val BRIEF_FROM_FONT_SCALE = 1.5f

/** The next reminder across the garden, over the bottom of the map. A tap opens To do. */
@Composable
fun NextReminderBar(
    next: NextReminder,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** The reminder's garden, named only when it isn't the one on the map. */
    gardenName: String? = null,
) {
    val top = if (next.isThisWeek) {
        pluralStringResource(Res.plurals.todo_bar_this_week, next.thisWeek, next.thisWeek)
    } else {
        stringResource(Res.string.todo_bar_next)
    }
    val day = dayText(next, today)
    val action = actionText(next)
    val what = gardenName?.let { stringResource(Res.string.next_reminder_in_garden, action, it) } ?: action
    val spoken = stringResource(Res.string.a11y_todo_bar_line, day, what)
    val description = if (next.isThisWeek) {
        pluralStringResource(Res.plurals.a11y_todo_bar_this_week, next.thisWeek, next.thisWeek, spoken)
    } else {
        stringResource(Res.string.a11y_todo_bar_next, spoken)
    }
    val openLabel = stringResource(Res.string.a11y_todo_bar_open)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Spacing.ExtraSmall,
    ) {
        Row(
            modifier = Modifier
                .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                    onClick(openLabel) {
                        onClick()
                        true
                    }
                }
                .padding(horizontal = Spacing.Large, vertical = Spacing.Medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // At large text only the reminder and the arrow show, or the bar would take a third of the map.
            val isBrief = LocalDensity.current.fontScale >= BRIEF_FROM_FONT_SCALE
            if (!isBrief) {
                val planting = next.entry.planting
                CropIcon(planting.cropName, planting.variety, planting.isPlanned, CropIconSize)
            }
            Column(Modifier.weight(1f)) {
                if (!isBrief) {
                    Text(
                        top,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(Res.string.todo_bar_line, day, what),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text("›", style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** "Today", the weekday within this week, or the date. */
@Composable
private fun dayText(next: NextReminder, today: LocalDate): String {
    val date = next.entry.date
    return when {
        date == today -> stringResource(Res.string.date_today)
        next.isThisWeek -> date.dayOfWeek.toShortName(LocalLocale.current)
        else -> date.toShortDate(withYear = date.year != today.year)
    }
}

@Composable
private fun actionText(next: NextReminder): String {
    val reminder = next.entry.reminder
    val name = next.entry.planting.displayName
    val title = reminderTitle(reminder)
    val count = next.plantingCount
    return when {
        reminder.type == ReminderType.Harvest -> stringResource(Res.string.todo_bar_may_be_ready, name)

        count > 1 && reminder.type == ReminderType.Custom ->
            pluralStringResource(Res.plurals.todo_group_title_custom, count, title, count)

        count > 1 && reminder.type == ReminderType.Plant ->
            pluralStringResource(Res.plurals.todo_group_title_plant, count, count)

        count > 1 -> pluralStringResource(Res.plurals.todo_group_title, count, title, count)

        reminder.type == ReminderType.Custom -> stringResource(Res.string.todo_bar_action_custom, title, name)

        else -> stringResource(Res.string.todo_bar_action, title, name)
    }
}

/** The bar's content for [state], or null while there is nothing to say or something else is at the bottom. */
@Composable
fun nextReminderFor(state: YardUiState): NextReminder? {
    if (state.isWelcoming || state.isTrayOpen || state.adding != null) return null
    val firstDay = firstDayOfWeek(LocalLocale.current)
    return remember(state.plantings, state.beds, state.gardens, state.reminderBook, state.today, firstDay) {
        val beds = state.gardens.flatMap { it.beds }.ifEmpty { state.beds }
        val bedNames = beds.associate { it.id to it.name }
        val entries = listedEntries(state.plantings.values.flatten(), bedNames, state.reminderBook, state.today)
            .inGardens(beds, emptyList())
        nextReminder(entries, state.today, weekEnd(state.today, firstDay))
    }
}

@Preview
@Composable
private fun NextReminderBarPreview() {
    GardenTheme {
        val entry = TodoPreviewData.state.sections.first().lines.first().entries.first()
        NextReminderBar(
            NextReminder(entry, thisWeek = 3, isThisWeek = true, plantingCount = 1),
            TodoPreviewData.today,
            onClick = {},
        )
    }
}
