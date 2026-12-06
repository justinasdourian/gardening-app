package com.gardeningapp.ui.yard

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.ui.theme.GardenTheme

/** Says the yard holds as many beds as it can. */
@Composable
fun YardFullDialog(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(R.string.full_title)) },
        text = {
            Text(pluralStringResource(R.plurals.full_body, GardenRepository.MAX_BEDS, GardenRepository.MAX_BEDS))
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}

@Preview
@Composable
private fun YardFullDialogPreview() {
    GardenTheme {
        YardFullDialog(onDismiss = {})
    }
}
