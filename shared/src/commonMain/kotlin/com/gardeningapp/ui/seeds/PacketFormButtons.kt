package com.gardeningapp.ui.seeds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_form_save
import com.gardeningapp.shared.resources.packet_form_save_another
import com.gardeningapp.shared.resources.packet_form_save_scan_another
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val ButtonHeight = 48.dp
private val OutlineWidth = 1.5.dp
private const val ADD_ANOTHER_WEIGHT = 1.35f

/** From this font scale up the two buttons stack, so neither label wraps. */
private const val STACK_FROM_FONT_SCALE = 1.3f

/**
 * Save and Save and add another (Save and scan another after a scan), side by side, or stacked at large font sizes. A null [onSaveAndAddAnother]
 * (editing a packet) leaves Save alone.
 */
@Composable
internal fun PacketFormButtons(
    canSave: Boolean,
    onSave: () -> Unit,
    onSaveAndAddAnother: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isScanned: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val outlineColor = if (canSave) colors.primary else colors.surfaceContainerHigh
    val addAnother: @Composable (Modifier) -> Unit = { buttonModifier ->
        OutlinedButton(
            onClick = { onSaveAndAddAnother?.invoke() },
            enabled = canSave,
            modifier = buttonModifier.heightIn(min = ButtonHeight),
            border = BorderStroke(OutlineWidth, outlineColor),
        ) {
            val label = if (isScanned) Res.string.packet_form_save_scan_another else Res.string.packet_form_save_another
            Text(stringResource(label), fontWeight = FontWeight.SemiBold)
        }
    }
    val save: @Composable (Modifier) -> Unit = { buttonModifier ->
        Button(onClick = onSave, enabled = canSave, modifier = buttonModifier.heightIn(min = ButtonHeight)) {
            Text(stringResource(Res.string.packet_form_save), fontWeight = FontWeight.SemiBold)
        }
    }
    if (onSaveAndAddAnother == null) {
        Row(modifier = modifier.fillMaxWidth().padding(Spacing.Medium)) { save(Modifier.fillMaxWidth()) }
    } else if (LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE) {
        Column(
            modifier = modifier.fillMaxWidth().padding(Spacing.Medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            save(Modifier.fillMaxWidth())
            addAnother(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth().padding(Spacing.Medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            addAnother(Modifier.weight(ADD_ANOTHER_WEIGHT))
            save(Modifier.weight(1f))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PacketFormButtonsPreview() {
    GardenTheme { PacketFormButtons(canSave = true, onSave = {}, onSaveAndAddAnother = {}) }
}
