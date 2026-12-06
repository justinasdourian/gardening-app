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
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

private val TileSize = 56.dp
private val TileCornerRadius = 12.dp
private val LabelColumnWidth = 110.dp

/** What's in a planted square, with Edit and Clear. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantingDetailsSheet(
    planting: Planting,
    today: LocalDate,
    onEditClick: () -> Unit,
    onClearClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        PlantingDetails(planting, today, onEditClick, onClearClick)
    }
}

@Composable
private fun PlantingDetails(planting: Planting, today: LocalDate, onEditClick: () -> Unit, onClearClick: () -> Unit) {
    val isPlanned = planting.isPlanned(today)
    val daysAway = daysBetween(today, planting.plantedDate)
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
                label = stringResource(if (isPlanned) R.string.details_planned_for else R.string.details_planted),
                value = planting.plantedDate.toDisplayString(),
            )
            val days = if (isPlanned) daysAway else -daysAway
            DetailRow(
                label = stringResource(if (isPlanned) R.string.details_starts_in else R.string.details_in_ground),
                value = pluralStringResource(R.plurals.day_count, days, days),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onClearClick) {
                Text(stringResource(R.string.details_clear), color = MaterialTheme.colorScheme.error)
            }
            FilledTonalButton(onClick = onEditClick) { Text(stringResource(R.string.details_edit)) }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(LabelColumnWidth),
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview
@Composable
private fun PlantingDetailsPreview() {
    GardenTheme {
        PlantingDetails(PlantingPreviewData.garlic, PlantingPreviewData.today, onEditClick = {}, onClearClick = {})
    }
}

@Preview
@Composable
private fun PlannedPlantingDetailsPreview() {
    GardenTheme {
        PlantingDetails(PlantingPreviewData.peas, PlantingPreviewData.today, onEditClick = {}, onClearClick = {})
    }
}
