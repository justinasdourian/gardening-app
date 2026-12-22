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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.R
import com.gardeningapp.ui.theme.Spacing
import java.time.Month
import java.time.format.TextStyle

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
    items(state.undated, key = { "undated-${it.reminderId}" }) { UndatedRow(it, callbacks.onEdit) }
    if (state.sections.isEmpty() && state.undated.isEmpty()) {
        item(key = "empty") { Empty(state.hasPlantings, callbacks.onGoToGarden) }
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
            TextButton(onClick = onClearEarlier) { Text(stringResource(R.string.todo_clear_reminders)) }
        }
    }
}

@Composable
private fun headingText(heading: TodoHeading): String = when (heading) {
    TodoHeading.Today -> stringResource(R.string.date_today)
    TodoHeading.Earlier -> stringResource(R.string.todo_section_earlier)
    TodoHeading.ThisWeek -> stringResource(R.string.todo_section_this_week)
    TodoHeading.NextWeek -> stringResource(R.string.todo_section_next_week)
    is TodoHeading.LaterThisMonth -> stringResource(R.string.todo_section_later_in, monthName(heading.month))
    is TodoHeading.LaterMonth -> monthName(heading.month)
    is TodoHeading.Year -> heading.year.toString()
}

@Composable
private fun monthName(month: Month): String =
    month.getDisplayName(TextStyle.FULL_STANDALONE, LocalLocale.current.platformLocale)

@Composable
private fun UndatedRow(harvest: UndatedHarvest, onEdit: (Long) -> Unit) {
    TextButton(
        onClick = { onEdit(harvest.reminderId) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.Small, vertical = Spacing.ExtraSmall),
    ) {
        Text(
            text = stringResource(R.string.todo_no_harvest_date, harvest.name),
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
        val text = if (hasPlantings) R.string.todo_empty_no_reminders else R.string.todo_empty
        Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
        if (!hasPlantings) {
            Button(onClick = onGoToGarden, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.todo_empty_action))
            }
        }
    }
}
