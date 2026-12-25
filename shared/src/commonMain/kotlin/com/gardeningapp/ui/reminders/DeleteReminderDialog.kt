package com.gardeningapp.ui.reminders

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_delete
import com.gardeningapp.shared.resources.reminder_delete_body
import com.gardeningapp.shared.resources.reminder_delete_body_harvest
import com.gardeningapp.shared.resources.reminder_delete_body_repeats
import com.gardeningapp.shared.resources.reminder_delete_keep
import com.gardeningapp.shared.resources.reminder_delete_title
import org.jetbrains.compose.resources.stringResource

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
    // A harvest date stays on the planting, so its text promises less and names only the planting.
    val body = when {
        reminder.type == ReminderType.Harvest -> stringResource(Res.string.reminder_delete_body_harvest, name)

        reminder.everyDays == null ->
            stringResource(Res.string.reminder_delete_body, reminderTitle(reminder), name, bedName)

        else -> stringResource(Res.string.reminder_delete_body_repeats, reminderTitle(reminder), name, bedName)
    }
    AlertDialog(
        onDismissRequest = onKeep,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(stringResource(Res.string.reminder_delete_title)) },
        text = {
            Text(
                text = body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.reminder_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(Res.string.reminder_delete_keep)) } },
    )
}
