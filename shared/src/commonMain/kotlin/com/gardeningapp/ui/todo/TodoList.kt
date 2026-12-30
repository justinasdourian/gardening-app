package com.gardeningapp.ui.todo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.date_today
import com.gardeningapp.shared.resources.todo_clear_reminders
import com.gardeningapp.shared.resources.todo_empty
import com.gardeningapp.shared.resources.todo_empty_action
import com.gardeningapp.shared.resources.todo_empty_garden
import com.gardeningapp.shared.resources.todo_empty_no_reminders
import com.gardeningapp.shared.resources.todo_no_harvest_date
import com.gardeningapp.shared.resources.todo_section_earlier
import com.gardeningapp.shared.resources.todo_section_later_in
import com.gardeningapp.shared.resources.todo_section_next_week
import com.gardeningapp.shared.resources.todo_section_this_week
import com.gardeningapp.ui.components.EmptyGarden
import com.gardeningapp.ui.components.toFullName
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.stringResource

/** The sections of the list, then the harvests with no date, or what to say when there is nothing. */
fun LazyListScope.todoList(state: TodoUiState, callbacks: TodoCallbacks) {
    state.sections.forEach { section ->
        item(key = "heading-${section.heading}") { Heading(section.heading, callbacks.onClearEarlier) }
        items(section.lines, key = { it.key }) { line ->
            TodoLineRow(
                line = line,
                isOpen = state.openKey == line.key,
                unticked = state.unticked,
                today = state.today,
                callbacks = callbacks,
                modifier = Modifier.padding(horizontal = Spacing.Small),
            )
        }
    }
    // Its details have Suggest timing and the Harvest reminder, so it needn't open the date sheet.
    items(state.undated, key = { "undated-${it.reminderId}" }) { UndatedRow(it, callbacks.onSeePlanting) }
    if (state.sections.isEmpty() && state.undated.isEmpty()) {
        val garden = state.filteredGarden
        item(key = "empty") {
            if (garden == null) {
                Empty(state.hasPlantings, callbacks.onGoToGarden)
            } else {
                EmptyGarden(
                    text = stringResource(Res.string.todo_empty_garden, garden.name),
                    onShowAll = { callbacks.onFilter(null) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Heading(heading: TodoHeading, onClearEarlier: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.Large, vertical = Spacing.Small),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = headingText(heading),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(vertical = Spacing.Small).semantics { heading() },
        )
        if (heading == TodoHeading.Earlier) {
            TextButton(onClick = onClearEarlier) { Text(stringResource(Res.string.todo_clear_reminders)) }
        }
    }
}

@Composable
private fun headingText(heading: TodoHeading): String = when (heading) {
    TodoHeading.Today -> stringResource(Res.string.date_today)
    TodoHeading.Earlier -> stringResource(Res.string.todo_section_earlier)
    TodoHeading.ThisWeek -> stringResource(Res.string.todo_section_this_week)
    TodoHeading.NextWeek -> stringResource(Res.string.todo_section_next_week)
    is TodoHeading.LaterThisMonth -> stringResource(Res.string.todo_section_later_in, monthName(heading.month))
    is TodoHeading.LaterMonth -> monthName(heading.month)
    is TodoHeading.Year -> heading.year.toString()
}

@Composable
private fun monthName(month: Month): String = month.toFullName(LocalLocale.current)

@Composable
private fun UndatedRow(harvest: UndatedHarvest, onOpen: (plantingId: Long) -> Unit) {
    TextButton(
        onClick = { onOpen(harvest.plantingId) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.Small, vertical = Spacing.ExtraSmall),
    ) {
        Text(
            text = stringResource(Res.string.todo_no_harvest_date, harvest.name),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Empty(hasPlantings: Boolean, onGoToGarden: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.ExtraExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.Large),
    ) {
        val text = if (hasPlantings) Res.string.todo_empty_no_reminders else Res.string.todo_empty
        Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
        if (!hasPlantings) {
            Button(onClick = onGoToGarden, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.todo_empty_action))
            }
        }
    }
}
