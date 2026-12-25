package com.gardeningapp.ui.seeds

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.seeds_add_by_typing
import com.gardeningapp.shared.resources.seeds_add_packet
import com.gardeningapp.shared.resources.seeds_scan
import com.gardeningapp.ui.components.ScanIcon
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val PlusIcon = strokeIcon("Add", "M12 5v14M5 12h14")
private val ButtonHeight = 52.dp
private val OutlineWidth = 1.5.dp

/**
 * The buttons that float at the bottom center of the Seeds list: "Scan a packet" with a round + beside it for
 * typing one in, or on a phone without a camera, the one "Add a packet" pill.
 */
@Composable
internal fun PacketButtons(canScan: Boolean, onScan: () -> Unit, onType: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        ExtendedFloatingActionButton(
            onClick = if (canScan) onScan else onType,
            modifier = Modifier.heightIn(min = ButtonHeight),
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(if (canScan) ScanIcon else PlusIcon, contentDescription = null)
            Text(
                text = stringResource(if (canScan) Res.string.seeds_scan else Res.string.seeds_add_packet),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = Spacing.Small),
            )
        }
        if (canScan) {
            FloatingActionButton(
                onClick = onType,
                modifier = Modifier
                    .size(ButtonHeight)
                    .border(OutlineWidth, MaterialTheme.colorScheme.primary, CircleShape),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(PlusIcon, contentDescription = stringResource(Res.string.seeds_add_by_typing))
            }
        }
    }
}

@Preview
@Composable
private fun PacketButtonsPreview() {
    GardenTheme { PacketButtons(canScan = true, onScan = {}, onType = {}) }
}
