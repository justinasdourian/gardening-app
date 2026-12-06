package com.gardeningapp.ui.notes

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.ui.theme.GardenTheme

/** Asks before unsaved notes are thrown away. */
@Composable
fun DiscardNotesDialog(
    cropName: String,
    onKeepEditing: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(stringResource(R.string.notes_discard_title)) },
        text = {
            Text(
                text = stringResource(R.string.notes_discard_body, cropName.lowercase()),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onDiscard) {
                Text(stringResource(R.string.notes_discard_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onKeepEditing) { Text(stringResource(R.string.notes_discard_keep)) } },
    )
}

@Preview
@Composable
private fun DiscardNotesDialogPreview() {
    GardenTheme { DiscardNotesDialog(cropName = "Tomato", onKeepEditing = {}, onDiscard = {}) }
}
