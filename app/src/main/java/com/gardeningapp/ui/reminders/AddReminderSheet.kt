package com.gardeningapp.ui.reminders

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.R
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderType

/** What can be added to [planting]: Thin or Fertilize if it isn't on, one from her list, or a new one. */
@Composable
fun AddReminderSheet(
    planting: Planting,
    subtitle: String,
    book: ReminderBook,
    callbacks: ReminderCallbacks,
    message: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = book.of(planting.id).filterNot { it.isFinished }
    val on = current.filter { ReminderSchedule.isOn(it, book.usual) }
    ReminderSheetFrame(
        title = stringResource(R.string.reminder_add_title),
        subtitle = subtitle,
        onDismiss = callbacks.onDismiss,
        message = message,
        modifier = modifier,
    ) {
        listOf(ReminderType.Thin, ReminderType.Fertilize)
            .filter { type -> on.none { it.type == type } }
            .forEach { type ->
                Choice(stringResource(type.labelRes)) { callbacks.onAddType(type) }
            }
        val mine = book.saved.filter { saved -> current.none { it.title == saved.title } }
        if (mine.isNotEmpty()) {
            Text(
                text = stringResource(R.string.reminder_yours),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            mine.forEach { saved -> Choice(saved.title) { callbacks.onAddCustom(saved.id) } }
        }
        Choice(stringResource(R.string.reminder_new)) { callbacks.onAddCustom(null) }
    }
}

@Composable
private fun Choice(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) { Text(text) }
}
