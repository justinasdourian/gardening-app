package com.gardeningapp.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_check_connection
import com.gardeningapp.shared.resources.account_delete_body
import com.gardeningapp.shared.resources.account_delete_failed
import com.gardeningapp.shared.resources.account_delete_keep
import com.gardeningapp.shared.resources.account_delete_title
import com.gardeningapp.shared.resources.account_delete_wrong_body
import com.gardeningapp.shared.resources.account_delete_wrong_title
import com.gardeningapp.shared.resources.account_deleting
import com.gardeningapp.shared.resources.account_sign_out
import com.gardeningapp.shared.resources.account_sign_out_body
import com.gardeningapp.shared.resources.account_sign_out_keep
import com.gardeningapp.shared.resources.account_sign_out_never_saved
import com.gardeningapp.shared.resources.account_sign_out_title
import com.gardeningapp.shared.resources.account_sign_out_unsaved
import com.gardeningapp.shared.resources.account_try_again
import com.gardeningapp.shared.resources.dismiss
import com.gardeningapp.shared.resources.harvest_delete_confirm
import com.gardeningapp.shared.resources.other_account_body
import com.gardeningapp.shared.resources.other_account_cancel
import com.gardeningapp.shared.resources.other_account_confirm
import com.gardeningapp.shared.resources.other_account_title
import com.gardeningapp.ui.components.UndoWarningText
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The callbacks of every account dialog. */
data class AccountDialogCallbacks(
    val onAddCopies: () -> Unit = {},
    val onCancelSignIn: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onDismiss: () -> Unit = {},
)

/** [dialog], over whatever she is on. [email] is the account's. */
@Composable
internal fun AccountDialogs(
    dialog: AccountDialog,
    email: String,
    gardenCount: Int,
    callbacks: AccountDialogCallbacks,
    modifier: Modifier = Modifier,
) {
    val count = gardenCount.coerceAtLeast(1)
    when (dialog) {
        AccountDialog.AddCopies -> Question(
            title = stringResource(Res.string.other_account_title),
            confirm = stringResource(Res.string.other_account_confirm),
            onConfirm = callbacks.onAddCopies,
            cancel = stringResource(Res.string.other_account_cancel),
            onCancel = callbacks.onCancelSignIn,
            modifier = modifier,
        ) { Text(stringResource(Res.string.other_account_body)) }

        is AccountDialog.SignOut -> Question(
            title = stringResource(Res.string.account_sign_out_title),
            confirm = stringResource(Res.string.account_sign_out),
            onConfirm = callbacks.onSignOut,
            cancel = stringResource(Res.string.account_sign_out_keep),
            onCancel = callbacks.onDismiss,
            modifier = modifier,
        ) { SignOutBody(dialog, count) }

        AccountDialog.Delete -> Question(
            title = stringResource(Res.string.account_delete_title),
            confirm = stringResource(Res.string.harvest_delete_confirm),
            onConfirm = callbacks.onDelete,
            cancel = stringResource(Res.string.account_delete_keep),
            onCancel = callbacks.onDismiss,
            modifier = modifier,
            isDestructive = true,
        ) { UndoWarningText(pluralStringResource(Res.plurals.account_delete_body, count)) }

        AccountDialog.Deleting -> Deleting(modifier)

        AccountDialog.DeleteFailed -> Question(
            title = stringResource(Res.string.account_delete_failed),
            confirm = stringResource(Res.string.account_try_again),
            onConfirm = callbacks.onDelete,
            cancel = stringResource(Res.string.dismiss),
            onCancel = callbacks.onDismiss,
            modifier = modifier,
        ) { Text(stringResource(Res.string.account_check_connection)) }

        AccountDialog.WrongAccount -> Question(
            title = stringResource(Res.string.account_delete_wrong_title),
            confirm = stringResource(Res.string.account_try_again),
            onConfirm = callbacks.onDelete,
            cancel = stringResource(Res.string.dismiss),
            onCancel = callbacks.onDismiss,
            modifier = modifier,
        ) { Text(stringResource(Res.string.account_delete_wrong_body, email)) }
    }
}

@Composable
private fun SignOutBody(dialog: AccountDialog.SignOut, gardenCount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        Text(pluralStringResource(Res.plurals.account_sign_out_body, gardenCount))
        val since = dialog.unsavedSince ?: return
        Text(
            if (dialog.isNeverSaved) {
                stringResource(Res.string.account_sign_out_never_saved)
            } else {
                stringResource(Res.string.account_sign_out_unsaved, savedTime(since))
            },
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun Question(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    cancel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    body: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = modifier,
        title = { Text(title) },
        text = body,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                val color = MaterialTheme.colorScheme.run { if (isDestructive) error else primary }
                Text(confirm, color = color)
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(cancel) } },
    )
}

/** It can't be dismissed, since the account is already going. */
@Composable
private fun Deleting(modifier: Modifier = Modifier) {
    AlertDialog(
        onDismissRequest = {},
        modifier = modifier,
        text = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Large),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text(stringResource(Res.string.account_deleting))
            }
        },
        confirmButton = {},
    )
}

@Preview
@Composable
private fun AccountDialogsPreview() {
    GardenTheme { AccountDialogs(AccountDialog.Delete, "robin@example.com", 1, AccountDialogCallbacks()) }
}
