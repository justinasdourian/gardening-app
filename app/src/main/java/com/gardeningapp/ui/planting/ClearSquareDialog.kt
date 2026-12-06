package com.gardeningapp.ui.planting

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.components.DateField
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

/** Asks when the crop came out, since clearing is often logged late. */
@Composable
fun ClearSquareDialog(
    planting: Planting,
    removedDate: LocalDate,
    latestDate: LocalDate,
    today: LocalDate,
    @StringRes errorRes: Int?,
    onRemovedDateChange: (LocalDate) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(stringResource(R.string.clear_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                Text(
                    text = stringResource(R.string.clear_body, planting.cropName.lowercase()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DateField(
                    label = stringResource(R.string.clear_removal_date),
                    date = removedDate,
                    onDateChange = onRemovedDateChange,
                    modifier = Modifier.fillMaxWidth(),
                    hint = removalDateHint(planting.plantedDate, removedDate, today),
                    // The data layer rejects removal before planting, so don't offer those dates.
                    earliestDate = planting.plantedDate,
                    // A future removal would hide the crop from the map today, so only today or earlier.
                    latestDate = latestDate,
                )
                errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.clear_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** "Today · 4 days in the ground". */
@Composable
private fun removalDateHint(plantedDate: LocalDate, removedDate: LocalDate, today: LocalDate): String {
    val daysInGround = daysBetween(plantedDate, removedDate)
    return pluralStringResource(R.plurals.clear_date_hint, daysInGround, relativeDay(removedDate, today), daysInGround)
}

@Preview
@Composable
private fun ClearSquareDialogPreview() {
    GardenTheme {
        ClearSquareDialog(
            planting = PlantingPreviewData.garlic,
            removedDate = PlantingPreviewData.today,
            latestDate = PlantingPreviewData.today,
            today = PlantingPreviewData.today,
            errorRes = null,
            onRemovedDateChange = {},
            onConfirm = {},
            onCancel = {},
        )
    }
}
