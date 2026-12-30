package com.gardeningapp.ui.yard

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.cancel
import com.gardeningapp.shared.resources.remove_body_archive
import com.gardeningapp.shared.resources.remove_body_delete
import com.gardeningapp.shared.resources.remove_confirm
import com.gardeningapp.shared.resources.remove_title
import com.gardeningapp.ui.components.UndoWarningText
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.stringResource

/** Confirms removing an empty bed. The wording says whether its planting history is kept. */
@Composable
fun RemoveBedDialog(
    bedName: String,
    hasHistory: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = modifier,
        title = { Text(stringResource(Res.string.remove_title, bedName)) },
        text = {
            UndoWarningText(
                stringResource(if (hasHistory) Res.string.remove_body_archive else Res.string.remove_body_delete),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.remove_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Preview
@Composable
private fun RemoveBedDialogPreview() {
    GardenTheme {
        RemoveBedDialog(bedName = "Garlic bed", hasHistory = true, onConfirm = {}, onCancel = {})
    }
}
