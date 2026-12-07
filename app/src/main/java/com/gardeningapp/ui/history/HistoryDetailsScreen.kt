package com.gardeningapp.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.components.DetailRow
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.planting.CropTile
import com.gardeningapp.ui.planting.daysBetween
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

private val TileSize = 56.dp
private val TileCornerRadius = 12.dp
private val BackIcon = strokeIcon("Back", "M19 12H5M11 6l-6 6 6 6")

/** How one planting went: where and when it grew, and its notes, which are all that can change here. */
@Composable
fun HistoryDetailsScreen(
    entry: HistoryEntry?,
    today: LocalDate,
    onBack: () -> Unit,
    onNotesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.safeDrawingPadding()) {
            BackHeader(onBack)
            if (entry != null) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Small),
                    verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge),
                ) {
                    CropHeading(entry.planting)
                    Facts(entry, today)
                    HorizontalDivider()
                    Notes(entry.planting.notes, onNotesClick)
                }
            }
        }
    }
}

@Composable
private fun BackHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
    ) {
        IconButton(onClick = onBack) {
            Icon(BackIcon, contentDescription = stringResource(R.string.history_back))
        }
        Text(stringResource(R.string.tab_history), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun CropHeading(planting: Planting) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        CropTile(
            cropName = planting.cropName,
            tint = GardenTheme.colors.cropTint(planting.cropId),
            isPlanned = false,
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
}

@Composable
private fun Facts(entry: HistoryEntry, today: LocalDate) {
    val planting = entry.planting
    val removed = planting.removedDate
    val days = daysBetween(planting.plantedDate, removed ?: today)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        DetailRow(stringResource(R.string.history_bed), entry.bedName)
        DetailRow(
            label = stringResource(R.string.details_plants),
            value = pluralStringResource(R.plurals.plant_count, planting.plantCount, planting.plantCount),
        )
        DetailRow(stringResource(R.string.details_planted), planting.plantedDate.toDisplayString())
        DetailRow(
            label = stringResource(R.string.history_came_out),
            value = removed?.toDisplayString() ?: stringResource(R.string.history_still_growing),
        )
        DetailRow(
            label = stringResource(if (removed == null) R.string.history_growing_for else R.string.history_grew_for),
            value = pluralStringResource(R.plurals.history_days, days, days),
        )
    }
}

@Composable
private fun Notes(notes: String?, onNotesClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.notes_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onNotesClick) {
                Text(stringResource(if (notes == null) R.string.notes_add else R.string.notes_edit))
            }
        }
        if (notes == null) {
            Text(
                text = stringResource(R.string.notes_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(notes, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Preview
@Composable
private fun HistoryDetailsPreview() {
    GardenTheme {
        HistoryDetailsScreen(
            entry = HistoryPreviewData.entry,
            today = LocalDate.of(2027, 10, 4),
            onBack = {},
            onNotesClick = {},
        )
    }
}
