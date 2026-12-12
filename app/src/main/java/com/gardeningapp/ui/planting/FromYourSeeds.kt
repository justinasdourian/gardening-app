package com.gardeningapp.ui.planting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.components.labelRes
import com.gardeningapp.ui.seeds.SeedEstimate
import com.gardeningapp.ui.seeds.SeedsPreviewData
import com.gardeningapp.ui.seeds.seedEstimate
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val RowMinHeight = 56.dp
private val SelectedBorder = 2.dp

/** The packets of the crop being planted, to pick the one being sown from. Tapping the pick again unpicks it. */
@Composable
fun FromYourSeeds(
    packets: List<SeedPacket>,
    pickedId: Long?,
    onPick: (packetId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = stringResource(R.string.form_from_seeds),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            packets.forEach { packet ->
                PacketChoice(packet, isPicked = packet.id == pickedId, onClick = { onPick(packet.id) })
            }
        }
        Text(
            text = stringResource(R.string.form_from_seeds_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PacketChoice(packet: SeedPacket, isPicked: Boolean, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (isPicked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainer,
        border = if (isPicked) BorderStroke(SelectedBorder, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = isPicked, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = RowMinHeight)
                .padding(start = Spacing.Large, end = Spacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = packet.variety ?: stringResource(R.string.seeds_no_variety),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = packetMeta(packet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // The row is the radio; this only draws it.
            RadioButton(selected = isPicked, onClick = null)
        }
    }
}

/** "2025 · Some, about 15 left": the year, then the level, and an estimate once it's not Full. */
@Composable
private fun packetMeta(packet: SeedPacket): String {
    val level = stringResource(packet.amount.labelRes)
    val estimate = seedEstimate(packet.amount, packet.seedCount) as? SeedEstimate.About
    val amount = if (estimate == null) {
        level
    } else {
        stringResource(
            R.string.form_packet_amount_estimate,
            level,
            pluralStringResource(R.plurals.seeds_estimate_about, estimate.count, estimate.count),
        )
    }
    val year = packet.year ?: return amount
    return stringResource(R.string.form_packet_meta, year.toString(), amount)
}

@Preview(showBackground = true)
@Composable
private fun FromYourSeedsPreview() {
    GardenTheme {
        FromYourSeeds(
            packets = SeedsPreviewData.packets.take(3),
            pickedId = SeedsPreviewData.packets.first().id,
            onPick = {},
            modifier = Modifier.padding(Spacing.Large),
        )
    }
}
