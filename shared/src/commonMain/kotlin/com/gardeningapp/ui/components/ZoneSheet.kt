package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.zone_change
import com.gardeningapp.shared.resources.zone_low
import com.gardeningapp.shared.resources.zone_name
import com.gardeningapp.shared.resources.zone_pick
import com.gardeningapp.shared.resources.zone_zip
import com.gardeningapp.shared.resources.zone_zip_hint
import com.gardeningapp.shared.resources.zone_zip_unknown
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Asks for a ZIP code and shows the zone it is in, with a list to pick from instead. The screen using it gives the
 * [title], what the button says and, the first time, a [body] that says what it is for.
 */
@Composable
fun ZoneSheet(
    title: String,
    buttonText: String,
    form: ZoneFormState,
    callbacks: ZoneCallbacks,
    modifier: Modifier = Modifier,
    body: String? = null,
) {
    ReminderSheetFrame(
        title = title,
        subtitle = null,
        onDismiss = callbacks.onDismiss,
        message = {},
        modifier = modifier,
        footer = {
            Button(
                onClick = callbacks.onSave,
                enabled = form.canSave,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.Medium),
            ) {
                Text(buttonText)
            }
        },
    ) {
        body?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        Column {
            val note = if (form.isZipUnknown) Res.string.zone_zip_unknown else Res.string.zone_zip_hint
            LabeledTextField(
                value = form.zipCode,
                onValueChange = callbacks.onZipChange,
                label = stringResource(Res.string.zone_zip),
                modifier = Modifier.fillMaxWidth(),
                hint = stringResource(note).takeIf { form.zone == null },
                isError = form.isZipUnknown,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            if (form.zone == null) {
                TextButton(onClick = callbacks.onPickerOpen) { Text(stringResource(Res.string.zone_pick)) }
            }
        }
        form.zone?.let { FoundZone(it, callbacks.onPickerOpen) }
    }
    if (form.isPicking) ZonePickerDialog(form.zone, callbacks.onPick, callbacks.onPickerClose)
}

@Composable
private fun FoundZone(zone: String, onChange: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = GardenTheme.colors.growingTag,
    ) {
        Column(Modifier.padding(start = Spacing.Large, end = Spacing.Large, top = Spacing.Medium)) {
            Text(
                text = stringResource(Res.string.zone_name, zone),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.zone_low, zoneRange(zone)),
                style = MaterialTheme.typography.bodyMedium,
                color = GardenTheme.colors.onGrowingTag,
            )
            TextButton(onClick = onChange, modifier = Modifier.outdentTextButton()) {
                Text(stringResource(Res.string.zone_change))
            }
        }
    }
}
