package com.gardeningapp.ui.seeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.theme.Spacing

private val CropIconSize = 32.dp

/** The Add packet pill (button plus gap) at normal font size; it grows with the font scale. */
private val ListBottomClearance = 84.dp

/** Packets under their crop's heading, with a line at the end for hidden used-up packets. */
@Composable
internal fun SeedsList(
    list: SeedList,
    currentYear: Int,
    onOpenPacket: (packetId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            bottom =
                ListBottomClearance * fontScale,
        ),
    ) {
        list.crops.forEach { crop ->
            item(key = "crop-${crop.cropId}") { CropHeading(crop) }
            items(crop.packets, key = { it.id }) { PacketRow(it, currentYear, onClick = { onOpenPacket(it.id) }) }
        }
        if (list.hiddenUsedUp > 0) item(key = "hidden") { HiddenUsedUp(list.hiddenUsedUp) }
    }
}

@Composable
private fun CropHeading(crop: SeedCrop) {
    Row(
        modifier = Modifier.padding(
            start = Spacing.Large,
            top = Spacing.Large,
            end = Spacing.Large,
            bottom = Spacing.Small,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        CropIcon(crop.name, isPlanned = false, size = CropIconSize)
        Text(
            text = crop.name,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            text = pluralStringResource(R.plurals.seeds_packet_count, crop.packets.size, crop.packets.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HiddenUsedUp(count: Int) {
    Column {
        HorizontalDivider(modifier = Modifier.padding(horizontal = Spacing.Large, vertical = Spacing.Large))
        Text(
            text = pluralStringResource(R.plurals.seeds_hidden_used_up, count, count),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.Large),
        )
    }
}
