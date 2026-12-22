package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.planting.PlantingPreviewData
import com.gardeningapp.ui.planting.areaSizeText
import com.gardeningapp.ui.planting.isPlanned
import com.gardeningapp.ui.planting.plantingDateLine
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

/**
 * The tray over the map for the selected [planting]: what it is, when it went in, its size, and Details, Clear
 * (Cancel plan while it is planned) and Close. [drawnArea] is the planting's area as drawn on the map.
 */
@Composable
fun SelectedPlantingTray(
    planting: Planting,
    drawnArea: BedArea,
    today: LocalDate,
    onDetailsClick: () -> Unit,
    onClearClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Spacing.Small,
    ) {
        Column(modifier = Modifier.padding(Spacing.Large)) {
            Text(
                text = planting.variety?.let { "${planting.cropName} · $it" } ?: planting.cropName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = plantingDateLine(planting, today),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = areaSizeText(drawnArea),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.Small),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
            ) {
                TextButton(onClick = onDetailsClick) { Text(stringResource(R.string.tray_details)) }
                TextButton(onClick = onClearClick) {
                    val label = if (planting.isPlanned(today)) R.string.tray_cancel_plan else R.string.tray_clear
                    Text(stringResource(label))
                }
                TextButton(onClick = onCloseClick) { Text(stringResource(R.string.dismiss)) }
            }
        }
    }
}

@Preview
@Composable
private fun SelectedPlantingTrayPreview() {
    GardenTheme {
        SelectedPlantingTray(
            planting = PlantingPreviewData.garlic,
            drawnArea = PlantingPreviewData.garlic.area,
            today = PlantingPreviewData.today,
            onDetailsClick = {},
            onClearClick = {},
            onCloseClick = {},
        )
    }
}
