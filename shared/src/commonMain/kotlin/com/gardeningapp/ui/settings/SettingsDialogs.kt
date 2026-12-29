package com.gardeningapp.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_delete
import com.gardeningapp.shared.resources.reminder_delete_keep
import com.gardeningapp.shared.resources.settings_delete_custom_body
import com.gardeningapp.shared.resources.settings_delete_custom_title
import com.gardeningapp.shared.resources.settings_reset_body
import com.gardeningapp.shared.resources.settings_reset_confirm
import com.gardeningapp.shared.resources.settings_reset_keep
import com.gardeningapp.shared.resources.settings_reset_title
import com.gardeningapp.ui.components.UndoWarningText
import org.jetbrains.compose.resources.stringResource

/** Asks before resetting the usual reminders or deleting one from her list. */
@Composable
internal fun SettingsDialogs(dialog: SettingsDialog, callbacks: SettingsCallbacks, modifier: Modifier = Modifier) {
    when (dialog) {
        SettingsDialog.None -> Unit

        SettingsDialog.Reset -> Confirm(
            title = stringResource(Res.string.settings_reset_title),
            body = stringResource(Res.string.settings_reset_body),
            isPermanent = true,
            keep = stringResource(Res.string.settings_reset_keep),
            confirm = stringResource(Res.string.settings_reset_confirm),
            onKeep = callbacks.onDismissDialog,
            onConfirm = callbacks.onConfirmReset,
            modifier = modifier,
        )

        is SettingsDialog.DeleteCustom -> Confirm(
            title = stringResource(Res.string.settings_delete_custom_title, dialog.title),
            body = stringResource(Res.string.settings_delete_custom_body),
            keep = stringResource(Res.string.reminder_delete_keep),
            confirm = stringResource(Res.string.reminder_delete),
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
    /** Ends the body with the warning that it can’t be undone. */
    isPermanent: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onKeep,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(title) },
        text = {
            val color = MaterialTheme.colorScheme.onSurfaceVariant
            if (isPermanent) UndoWarningText(body, color = color) else Text(body, color = color)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirm, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onKeep) { Text(keep) } },
    )
}
