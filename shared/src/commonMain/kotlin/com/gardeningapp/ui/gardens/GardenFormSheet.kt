package com.gardeningapp.ui.gardens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.Garden
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_garden_zone_change
import com.gardeningapp.shared.resources.garden_add_confirm
import com.gardeningapp.shared.resources.garden_edit_title
import com.gardeningapp.shared.resources.garden_name
import com.gardeningapp.shared.resources.garden_name_hint
import com.gardeningapp.shared.resources.garden_name_taken
import com.gardeningapp.shared.resources.garden_remove
import com.gardeningapp.shared.resources.garden_zone
import com.gardeningapp.shared.resources.garden_zone_change
import com.gardeningapp.shared.resources.gardens_add
import com.gardeningapp.shared.resources.reminder_save
import com.gardeningapp.shared.resources.settings_zone
import com.gardeningapp.shared.resources.settings_zone_none
import com.gardeningapp.shared.resources.zone_name
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.ReminderSheetFrame
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Adding a garden, or editing one: its name, its ZIP code and zone, and removing it. */
@Composable
fun GardenFormSheet(
    state: GardensUiState,
    onNameChange: (String) -> Unit,
    onChangeZone: () -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheet = state.sheet
    val edited = (sheet as? GardenSheet.Edit)?.let { edit ->
        state.gardens.firstOrNull { it.garden.id == edit.gardenId }
    }
    val (title, button, name) = when (sheet) {
        is GardenSheet.Add -> Triple(Res.string.gardens_add, Res.string.garden_add_confirm, sheet.name)
        is GardenSheet.Edit -> Triple(Res.string.garden_edit_title, Res.string.reminder_save, sheet.name)
        GardenSheet.None, GardenSheet.List -> return
    }
    ReminderSheetFrame(
        title = stringResource(title),
        subtitle = null,
        onDismiss = onDismiss,
        message = {},
        modifier = modifier,
        footer = {
            Button(
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.Medium),
            ) {
                Text(stringResource(button))
            }
        },
    ) {
        LabeledTextField(
            value = name,
            onValueChange = onNameChange,
            label = stringResource(Res.string.garden_name),
            placeholder = stringResource(Res.string.garden_name_hint),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            isError = state.takenName != null,
            hint = state.takenName?.let { stringResource(Res.string.garden_name_taken, it) },
            modifier = Modifier.fillMaxWidth(),
        )
        // With one garden, Settings has the ZIP code.
        if (sheet is GardenSheet.Add) {
            ZoneLine(sheet.zipCode, sheet.zone, onChangeZone)
        } else if (state.isMany && edited != null) {
            ZoneLine(edited.garden.zipCode, edited.garden.zone, onChangeZone)
        }
        if (sheet is GardenSheet.Edit && state.isMany) {
            TextButton(onClick = onRemove) {
                Text(stringResource(Res.string.garden_remove), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun ZoneLine(zipCode: String?, zone: String?, onChange: () -> Unit) {
    val spoken = stringResource(Res.string.a11y_garden_zone_change)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = when {
                zone == null -> stringResource(Res.string.settings_zone) + ": " +
                    stringResource(Res.string.settings_zone_none)

                zipCode == null -> stringResource(Res.string.zone_name, zone)

                else -> stringResource(Res.string.garden_zone, zipCode, zone)
            },
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onChange, modifier = Modifier.semantics { contentDescription = spoken }) {
            Text(stringResource(Res.string.garden_zone_change))
        }
    }
}

@Preview
@Composable
private fun GardenFormSheetPreview() {
    val gardens = listOf(GardenSummary(Garden(1, "My garden", "37206", "7b"), emptyList(), emptyList()))
    GardenTheme {
        GardenFormSheet(
            state = GardensUiState(gardens, sheet = GardenSheet.Add("Community plot", "37206", "7b")),
            onNameChange = {},
            onChangeZone = {},
            onSave = {},
            onRemove = {},
            onDismiss = {},
        )
    }
}
