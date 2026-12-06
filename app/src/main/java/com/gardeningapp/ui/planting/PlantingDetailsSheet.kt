package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

private val TileSize = 56.dp
private val TileCornerRadius = 12.dp

// Fits "Planting on" on one line at large font sizes.
private val LabelColumnWidth = 128.dp

/** What's in a planted square, with Edit and Clear. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantingDetailsSheet(
    planting: Planting,
    today: LocalDate,
    onEditClick: () -> Unit,
    onClearClick: () -> Unit,
    onNotesClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        PlantingDetails(planting, today, onEditClick, onClearClick, onNotesClick)
    }
}

@Composable
private fun PlantingDetails(
    planting: Planting,
    today: LocalDate,
    onEditClick: () -> Unit,
    onClearClick: () -> Unit,
    onNotesClick: () -> Unit,
) {
    val isPlanned = planting.isPlanned(today)
    Column(
        modifier = Modifier.padding(start = Spacing.ExtraLarge, end = Spacing.ExtraLarge, bottom = Spacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Large),
        ) {
            CropTile(
                cropName = planting.cropName,
                tint = GardenTheme.colors.cropTint(planting.cropId),
                isPlanned = isPlanned,
                cornerRadius = TileCornerRadius,
                modifier = Modifier.size(TileSize),
            )
            Column {
                Text(planting.cropName, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = planting.variety ?: stringResource(R.string.details_no_variety),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            DetailRow(
                label = stringResource(R.string.details_plants),
                value = pluralStringResource(R.plurals.plant_count, planting.plantCount, planting.plantCount),
            )
            DetailRow(
                label = stringResource(if (isPlanned) R.string.details_planting_on else R.string.details_planted),
                value = planting.plantedDate.toDisplayString(),
                subValue = relativeDay(planting.plantedDate, today),
            )
        }
        NotesCard(notes = planting.notes, onClick = onNotesClick)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onClearClick) {
                Text(
                    text = stringResource(if (isPlanned) R.string.details_cancel_plan else R.string.details_clear),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            FilledTonalButton(onClick = onEditClick) { Text(stringResource(R.string.details_edit)) }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, subValue: String? = null) {
    Row {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(LabelColumnWidth),
        )
        Column {
            Text(text = value, style = MaterialTheme.typography.bodyLarge)
            subValue?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview
@Composable
private fun PlantingDetailsPreview() {
    GardenTheme {
        PlantingDetails(
            planting = PlantingPreviewData.garlic,
            today = PlantingPreviewData.today,
            onEditClick = {},
            onClearClick = {},
            onNotesClick = {},
        )
    }
}

@Preview
@Composable
private fun PlannedPlantingDetailsPreview() {
    GardenTheme {
        PlantingDetails(
            planting = PlantingPreviewData.peas,
            today = PlantingPreviewData.today,
            onEditClick = {},
            onClearClick = {},
            onNotesClick = {},
        )
    }
}
