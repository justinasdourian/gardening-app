package com.gardeningapp.ui.seeds

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.PacketDetails
import com.gardeningapp.data.Sowing
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.history_growing
import com.gardeningapp.shared.resources.packet_sheet_planted
import com.gardeningapp.shared.resources.packet_sheet_planted_from
import com.gardeningapp.shared.resources.packet_sheet_sown
import com.gardeningapp.ui.components.Tag
import com.gardeningapp.ui.components.TagKind
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val ChevronIcon = strokeIcon("Open", "M9 6l6 6-6 6")

/**
 * The plantings that went in the ground from a packet, each with its bed and planted date, a Growing tag while
 * it still is, and a tap through to its History details unless [onOpenPlanting] is null.
 */
@Composable
internal fun PlantedFrom(
    details: PacketDetails,
    onOpenPlanting: ((plantingId: Long) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (details.plantedFrom.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = stringResource(Res.string.packet_sheet_planted_from),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        details.plantedFrom.forEachIndexed { index, entry ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            PlantedFromRow(entry, onClick = onOpenPlanting?.let { open -> { open(entry.planting.id) } })
        }
    }
}

@Composable
private fun PlantedFromRow(entry: HistoryEntry, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val planting = entry.planting
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .padding(vertical = Spacing.Small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = entry.bedName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = stringResource(
                    if (planting.sowing ==
                        Sowing.Sown
                    ) {
                        Res.string.packet_sheet_sown
                    } else {
                        Res.string.packet_sheet_planted
                    },
                    planting.plantedDate.toDisplayString(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (planting.isActive) Tag(stringResource(Res.string.history_growing), TagKind.Growing)
        if (onClick != null) {
            Icon(ChevronIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlantedFromPreview() {
    GardenTheme { PlantedFrom(SeedsPreviewData.details, onOpenPlanting = {}, Modifier.padding(Spacing.Large)) }
}
