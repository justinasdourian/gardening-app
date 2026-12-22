package com.gardeningapp.ui.reminders

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.gardeningapp.R
import com.gardeningapp.data.Reminder

/** Asks before deleting [reminder]. [name] is the planting's and [bedName] its bed's. */
@Composable
fun DeleteReminderDialog(
    reminder: Reminder,
    name: String,
    bedName: String,
    onConfirm: () -> Unit,
    onKeep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val body = if (reminder.everyDays == null) R.string.reminder_delete_body else R.string.reminder_delete_body_repeats
    AlertDialog(
        onDismissRequest = onKeep,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(stringResource(R.string.reminder_delete_title)) },
        text = {
            Text(
                text = stringResource(body, reminderTitle(reminder), name, bedName),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.reminder_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(R.string.reminder_delete_keep)) } },
    )
}
