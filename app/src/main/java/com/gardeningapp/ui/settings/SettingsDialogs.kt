package com.gardeningapp.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.gardeningapp.R

/** Asks before resetting the usual reminders or deleting one from her list. */
@Composable
internal fun SettingsDialogs(dialog: SettingsDialog, callbacks: SettingsCallbacks, modifier: Modifier = Modifier) {
    when (dialog) {
        SettingsDialog.None -> Unit

        SettingsDialog.Reset -> Confirm(
            title = stringResource(R.string.settings_reset_title),
            body = stringResource(R.string.settings_reset_body),
            keep = stringResource(R.string.settings_reset_keep),
            confirm = stringResource(R.string.settings_reset_confirm),
            onKeep = callbacks.onDismissDialog,
            onConfirm = callbacks.onConfirmReset,
            modifier = modifier,
        )

        is SettingsDialog.DeleteCustom -> Confirm(
            title = stringResource(R.string.settings_delete_custom_title, dialog.title),
            body = stringResource(R.string.settings_delete_custom_body),
            keep = stringResource(R.string.reminder_delete_keep),
            confirm = stringResource(R.string.reminder_delete),
            onKeep = callbacks.onDismissDialog,
            onConfirm = callbacks.onConfirmDelete,
            modifier = modifier,
        )
    }
}

@Composable
private fun Confirm(
    title: String,
    body: String,
    keep: String,
    confirm: String,
    onKeep: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onKeep,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(title) },
        text = { Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirm, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onKeep) { Text(keep) } },
    )
}
