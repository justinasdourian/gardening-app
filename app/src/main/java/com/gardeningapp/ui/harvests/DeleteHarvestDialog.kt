package com.gardeningapp.ui.harvests

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.ui.reminders.dayDate
import com.gardeningapp.ui.theme.GardenTheme
import kotlinx.datetime.LocalDate

/**
 * Asks before deleting the harvest of [date]. [onlyFrom] names the planting when this is all that makes it
 * harvesting, so deleting returns it to growing.
 */
@Composable
fun DeleteHarvestDialog(
    date: LocalDate,
    onlyFrom: String?,
    today: LocalDate,
    onConfirm: () -> Unit,
    onKeep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onKeep,
        modifier = modifier,
        title = { Text(stringResource(R.string.harvest_delete_title)) },
        text = {
            Text(
                if (onlyFrom == null) {
                    stringResource(R.string.harvest_delete_body, dayDate(date, today))
                } else {
                    stringResource(R.string.harvest_delete_body_only, onlyFrom)
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.harvest_delete_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(R.string.harvest_delete_keep)) } },
    )
}

@Preview
@Composable
private fun DeleteHarvestDialogPreview() {
    GardenTheme {
        DeleteHarvestDialog(LocalDate(2026, 7, 18), null, LocalDate(2026, 7, 20), onConfirm = {}, onKeep = {})
    }
}
