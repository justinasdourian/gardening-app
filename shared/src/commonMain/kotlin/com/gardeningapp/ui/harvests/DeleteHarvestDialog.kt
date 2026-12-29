package com.gardeningapp.ui.harvests

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.harvest_delete_body
import com.gardeningapp.shared.resources.harvest_delete_body_only
import com.gardeningapp.shared.resources.harvest_delete_confirm
import com.gardeningapp.shared.resources.harvest_delete_keep
import com.gardeningapp.shared.resources.harvest_delete_title
import com.gardeningapp.ui.reminders.dayDate
import com.gardeningapp.ui.theme.GardenTheme
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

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
        title = { Text(stringResource(Res.string.harvest_delete_title)) },
        text = {
            Text(
                if (onlyFrom == null) {
                    stringResource(Res.string.harvest_delete_body, dayDate(date, today))
                } else {
                    stringResource(Res.string.harvest_delete_body_only, onlyFrom)
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.harvest_delete_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(Res.string.harvest_delete_keep)) } },
    )
}

@Preview
@Composable
private fun DeleteHarvestDialogPreview() {
    GardenTheme {
        DeleteHarvestDialog(LocalDate(2026, 7, 18), null, LocalDate(2026, 7, 20), onConfirm = {}, onKeep = {})
    }
}
