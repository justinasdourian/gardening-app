package com.gardeningapp.ui.seeds

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.seeds_estimate_about
import com.gardeningapp.shared.resources.seeds_estimate_total
import com.gardeningapp.shared.resources.seeds_meta
import com.gardeningapp.shared.resources.seeds_no_variety
import com.gardeningapp.shared.resources.seeds_no_year
import com.gardeningapp.shared.resources.seeds_used_up
import com.gardeningapp.ui.components.SeedAmountIcon
import com.gardeningapp.ui.components.labelRes
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Left of a packet row lines up with the crop's name, past its icon. */
private val RowStart = 72.dp

/** From this font scale up the amount drops under the name instead of sitting beside it. */
private const val STACK_FROM_FONT_SCALE = 1.5f

/** One packet: its variety, year and source, and how much is left. */
@Composable
internal fun PacketRow(packet: SeedPacket, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isStacked = LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE
    val details: @Composable (Modifier) -> Unit = { PacketDetails(packet, it) }
    val amount: @Composable (Alignment.Horizontal) -> Unit = { PacketAmount(packet, it) }
    val padding = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(
        start = RowStart,
        end = Spacing.Large,
        top = Spacing.Small,
        bottom = Spacing.Small,
    )
    if (isStacked) {
        Column(modifier = modifier.then(padding), verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            details(Modifier)
            amount(Alignment.Start)
        }
    } else {
        Row(
            modifier = modifier.then(padding),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            details(Modifier.weight(1f))
            amount(Alignment.End)
        }
    }
}

@Composable
private fun PacketDetails(packet: SeedPacket, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = packet.variety ?: stringResource(Res.string.seeds_no_variety),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (packet.variety ==
                    null
                ) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (packet.isUsedUp) UsedUpTag()
        }
        Text(
            text = packetMeta(packet),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun UsedUpTag() {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Text(
            text = stringResource(Res.string.seeds_used_up),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = Spacing.Medium, vertical = Spacing.ExtraSmall),
        )
    }
}

/** The level word and seeds, and an estimate under them when the packet's count is known. Nothing when used up. */
@Composable
private fun PacketAmount(packet: SeedPacket, alignment: Alignment.Horizontal) {
    if (packet.isUsedUp) return
    Column(horizontalAlignment = alignment, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(packet.amount.labelRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            SeedAmountIcon(packet.amount)
        }
        when (val estimate = seedEstimate(packet.amount, packet.seedCount)) {
            is SeedEstimate.Total ->
                EstimateText(
                    pluralStringResource(
                        Res.plurals.seeds_estimate_total,
                        estimate.count,
                        estimate.count.toWholeNumber(),
                    ),
                )

            is SeedEstimate.About ->
                EstimateText(
                    pluralStringResource(
                        Res.plurals.seeds_estimate_about,
                        estimate.count,
                        estimate.count.toWholeNumber(),
                    ),
                )

            null -> Unit
        }
    }
}

@Composable
private fun EstimateText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Preview
@Composable
private fun PacketRowPreview() {
    GardenTheme {
        Column {
            SeedsPreviewData.packets.forEach { PacketRow(it, onClick = {}) }
        }
    }
}

@Composable
private fun packetMeta(packet: SeedPacket): String {
    val year = packetYearText(packet.year)
    val source = packet.source ?: return year
    return stringResource(Res.string.seeds_meta, year, source)
}

/** "2024", or "No year". */
@Composable
internal fun packetYearText(year: Int?): String = year?.toString() ?: stringResource(Res.string.seeds_no_year)
