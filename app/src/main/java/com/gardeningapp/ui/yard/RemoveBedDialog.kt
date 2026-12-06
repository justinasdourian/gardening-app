package com.gardeningapp.ui.yard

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
        title = { Text(stringResource(R.string.remove_title, bedName)) },
        text = { Text(stringResource(if (hasHistory) R.string.remove_body_archive else R.string.remove_body_delete)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.remove_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}

@Preview
@Composable
private fun RemoveBedDialogPreview() {
    GardenTheme {
        RemoveBedDialog(bedName = "Garlic bed", hasHistory = true, onConfirm = {}, onCancel = {})
    }
}
