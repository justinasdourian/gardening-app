package com.gardeningapp.ui.seeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.PacketDetails
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

/** The plantings that went in the ground from a packet, each with its bed, planted date and whether it grows. */
@Composable
internal fun PlantedFrom(details: PacketDetails, modifier: Modifier = Modifier) {
    if (details.plantedFrom.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        Text(
            text = stringResource(R.string.packet_sheet_planted_from),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        details.plantedFrom.forEach { PlantedFromRow(it) }
    }
}

@Composable
private fun PlantedFromRow(entry: HistoryEntry, modifier: Modifier = Modifier) {
    val planting = entry.planting
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = entry.bedName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = stringResource(R.string.packet_sheet_planted, planting.plantedDate.toDisplayString()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val removed = planting.removedDate
        if (removed == null) {
            GrowingTag()
        } else {
            Text(
                text = stringResource(R.string.packet_sheet_cleared, removed.toDisplayString()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GrowingTag() {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            text = stringResource(R.string.history_growing),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = Spacing.Medium, vertical = Spacing.ExtraSmall),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PlantedFromPreview() {
    GardenTheme { PlantedFrom(SeedsPreviewData.details, Modifier.padding(Spacing.Large)) }
}
