package com.gardeningapp.ui.seeds

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.matching_packets_order
import com.gardeningapp.shared.resources.matching_packets_title
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.SeedAmountIcon
import com.gardeningapp.ui.components.labelRes
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val CropIconSize = 40.dp

/** The packets already had of one variety, newest first. Each opens its packet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MatchingPacketsSheet(
    packets: List<SeedPacket>,
    onOpenPacket: (packetId: Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier.statusBarsPadding(),
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        properties = GardenSheetProperties,
    ) {
        MatchingPackets(packets, onOpenPacket)
    }
}

@Composable
private fun MatchingPackets(
    packets: List<SeedPacket>,
    onOpenPacket: (packetId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val first = packets.firstOrNull() ?: return
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = Spacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            modifier = Modifier.padding(horizontal = Spacing.ExtraLarge),
        ) {
            CropIcon(first.cropName, first.variety, isPlanned = false, size = CropIconSize)
            Column {
                Text(
                    text = stringResource(Res.string.matching_packets_title, first.variety ?: first.cropName),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(Res.string.matching_packets_order),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        packets.forEach { packet -> MatchingPacketRow(packet, onClick = { onOpenPacket(packet.id) }) }
    }
}

@Composable
private fun MatchingPacketRow(packet: SeedPacket, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Medium),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                packetYearText(packet.year),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            packet.source?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = stringResource(packet.amount.labelRes),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        SeedAmountIcon(packet.amount)
    }
}

@Preview(showBackground = true)
@Composable
private fun MatchingPacketsPreview() {
    GardenTheme { MatchingPackets(SeedsPreviewData.packets.take(2), onOpenPacket = {}) }
}
