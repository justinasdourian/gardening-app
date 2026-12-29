package com.gardeningapp.ui.planting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.form_from_seeds
import com.gardeningapp.shared.resources.form_new_packet
import com.gardeningapp.shared.resources.form_packet_amount_estimate
import com.gardeningapp.shared.resources.form_packet_clear
import com.gardeningapp.shared.resources.form_packet_meta
import com.gardeningapp.shared.resources.form_packet_title
import com.gardeningapp.shared.resources.seeds_estimate_about
import com.gardeningapp.shared.resources.seeds_no_variety
import com.gardeningapp.ui.components.labelRes
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.seeds.SeedEstimate
import com.gardeningapp.ui.seeds.SeedsPreviewData
import com.gardeningapp.ui.seeds.seedEstimate
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val RowMinHeight = 56.dp
private val SelectedBorder = 2.dp
private val ChipMinHeight = 48.dp
private val PlusIcon = strokeIcon("New packet", "M12 5v14M5 12h14")
private val CloseIcon = strokeIcon("Close", "M6 6l12 12M18 6L6 18")

/**
 * The packet being planted from. A [picked] packet shows alone, with a button to clear it. Otherwise the crop's
 * [packets] are listed to pick from, with a chip to add a new one. Tapping the pick again unpicks it too.
 */
@Composable
fun FromYourSeeds(
    packets: List<SeedPacket>,
    picked: SeedPacket?,
    onPick: (packetId: Long) -> Unit,
    onNewPacketClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = stringResource(Res.string.form_from_seeds),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        if (picked != null) {
            PickedPacket(picked, onClear = { onPick(picked.id) })
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                packets.forEach { packet ->
                    PacketChoice(packet, onClick = { onPick(packet.id) })
                }
            }
            AssistChip(
                onClick = onNewPacketClick,
                label = { Text(stringResource(Res.string.form_new_packet)) },
                leadingIcon = { Icon(PlusIcon, contentDescription = null) },
                modifier = Modifier.heightIn(min = ChipMinHeight),
            )
        }
    }
}

/** "Provider · 2025" with a close button, in the colors of a pick. */
@Composable
private fun PickedPacket(packet: SeedPacket, onClear: () -> Unit) {
    val name = packet.variety ?: packet.cropName
    val title = packet.year?.let { stringResource(Res.string.form_packet_title, name, it.toString()) } ?: name
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(SelectedBorder, MaterialTheme.colorScheme.primary),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = Spacing.Large)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = onClear) {
                Icon(CloseIcon, contentDescription = stringResource(Res.string.form_packet_clear, name))
            }
        }
    }
}

@Composable
private fun PacketChoice(packet: SeedPacket, onClick: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = RowMinHeight)
                .padding(start = Spacing.Large, end = Spacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = packet.variety ?: stringResource(Res.string.seeds_no_variety),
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
            Res.string.form_packet_amount_estimate,
            level,
            pluralStringResource(Res.plurals.seeds_estimate_about, estimate.count, estimate.count.toWholeNumber()),
        )
    }
    val year = packet.year ?: return amount
    return stringResource(Res.string.form_packet_meta, year.toString(), amount)
}

@Preview(showBackground = true)
@Composable
private fun PickedPacketPreview() {
    GardenTheme {
        FromYourSeeds(
            packets = SeedsPreviewData.packets.take(3),
            picked = SeedsPreviewData.packets.first(),
            onPick = {},
            onNewPacketClick = {},
            modifier = Modifier.padding(Spacing.Large),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FromYourSeedsPreview() {
    GardenTheme {
        FromYourSeeds(
            packets = SeedsPreviewData.packets.take(3),
            picked = null,
            onPick = {},
            onNewPacketClick = {},
            modifier = Modifier.padding(Spacing.Large),
        )
    }
}
