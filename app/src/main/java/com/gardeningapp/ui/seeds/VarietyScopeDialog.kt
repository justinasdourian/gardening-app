package com.gardeningapp.ui.seeds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val OutlineWidth = 1.5.dp

/** Asks whether a variety renamed on one packet changes on everything else that uses it, or just this packet. */
@Composable
fun VarietyScopeDialog(
    prompt: VarietyScopePrompt,
    onEverywhere: () -> Unit,
    onJustThisPacket: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(R.string.packet_scope_title, prompt.from)) },
        text = { Text(stringResource(R.string.packet_scope_body, prompt.from, usedOn(prompt), prompt.to)) },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                Button(onClick = onEverywhere, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.packet_scope_everywhere))
                }
                OutlinedButton(
                    onClick = onJustThisPacket,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.primary),
                ) {
                    Text(stringResource(R.string.packet_scope_just_this))
                }
            }
        },
    )
}

/** "2 other packets and 3 plantings", whichever of the two there are. */
@Composable
private fun usedOn(prompt: VarietyScopePrompt): String {
    val packets = prompt.otherPackets.takeIf { it > 0 }
        ?.let { pluralStringResource(R.plurals.packet_scope_other_packets, it, it) }
    val plantings = prompt.plantings.takeIf { it > 0 }
        ?.let { pluralStringResource(R.plurals.packet_scope_plantings, it, it) }
    return listOfNotNull(packets, plantings).joinToString(stringResource(R.string.packet_scope_and))
}

@Preview
@Composable
private fun VarietyScopeDialogPreview() {
    GardenTheme {
        VarietyScopeDialog(
            prompt = VarietyScopePrompt("Sungold", "Sun Gold", otherPackets = 1, plantings = 3),
            onEverywhere = {},
            onJustThisPacket = {},
            onDismiss = {},
        )
    }
}
