package com.gardeningapp.ui.todo

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.todo_calendar_empty_day
import com.gardeningapp.ui.components.MonthCalendar
import com.gardeningapp.ui.reminders.dayDate
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** The month, then the lines of the picked day. */
fun LazyListScope.todoCalendar(state: TodoUiState, callbacks: TodoCallbacks) {
    item(key = "month") {
        MonthCalendar(
            month = state.month,
            selected = state.day,
            today = state.today,
            onPick = callbacks.onDayPick,
            onMonthChange = callbacks.onMonthChange,
            modifier = Modifier.padding(horizontal = Spacing.Small),
            marks = state.marks,
        )
    }
    item(key = "day") {
        Text(
            text = dayDate(state.day, state.today),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(Spacing.Large).semantics { heading() },
        )
    }
    items(state.dayLines, key = { it.key }) { line ->
        TodoLineRow(
            line = line,
            isOpen = state.openKey == line.key,
            unticked = state.unticked,
            today = state.today,
            callbacks = callbacks,
            modifier = Modifier.padding(horizontal = Spacing.Small),
            showDate = false,
        )
    }
    if (state.dayLines.isEmpty()) {
        item(key = "no-reminders") {
            Text(
                text = stringResource(Res.string.todo_calendar_empty_day),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.Large),
            )
        }
    }
}
