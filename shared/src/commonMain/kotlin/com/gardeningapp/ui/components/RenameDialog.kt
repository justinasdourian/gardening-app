package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.CropNames
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.cancel
import com.gardeningapp.shared.resources.crop_sheet_plantings
import com.gardeningapp.shared.resources.rename_and
import com.gardeningapp.shared.resources.rename_confirm
import com.gardeningapp.shared.resources.rename_crop_taken
import com.gardeningapp.shared.resources.rename_name_body
import com.gardeningapp.shared.resources.rename_new_name
import com.gardeningapp.shared.resources.seeds_packet_count
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Asks for a new name for a crop or variety that [packetCount] packets and [plantingCount] plantings use.
 * [takenNames] are the other names of its kind. Typing one of them, in any letter case, shows [takenErrorRes] (given
 * that name) and turns Rename off, since renaming onto it would be a merge. A case-only change to [currentName] is
 * allowed.
 */
@Composable
fun RenameDialog(
    title: String,
    packetCount: Int,
    plantingCount: Int,
    currentName: String,
    takenNames: List<String>,
    takenErrorRes: StringResource,
    onRename: (name: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    val taken = takenNames.firstOrNull {
        CropNames.key(it) == CropNames.key(name) && CropNames.key(it) != CropNames.key(currentName)
    }
    val canRename = taken == null && CropNames.clean(name).isNotEmpty() && CropNames.clean(name) != currentName
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(title) },
        text = {
            val scroll = rememberScrollState()
            // Scrolls, or a field crashes where the keyboard leaves the dialog too little height for it.
            Column(
                modifier = Modifier.verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
            ) {
                Text(renameBody(packetCount, plantingCount))
                LabeledTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(Res.string.rename_new_name),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    isError = taken != null,
                    hint = taken?.let { stringResource(takenErrorRes, it) },
                    modifier = Modifier.fillMaxWidth().keepInViewWhileFocused(scroll),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onRename(CropNames.clean(name)) }, enabled = canRename) {
                Text(stringResource(Res.string.rename_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Preview
@Composable
private fun RenameDialogPreview() {
    GardenTheme {
        RenameDialog(
            title = "Rename Pepper",
            packetCount = 2,
            plantingCount = 3,
            currentName = "Pepper",
            takenNames = listOf("Tomato"),
            takenErrorRes = Res.string.rename_crop_taken,
            onRename = {},
            onDismiss = {},
        )
    }
}

/** What a rename changes, such as "2 packets and 3 plantings, History included", leaving out a zero count. */
@Composable
private fun renameBody(packets: Int, plantings: Int): String {
    val parts = listOfNotNull(
        packets.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.seeds_packet_count, it, it.toWholeNumber()) },
        plantings.takeIf {
            it > 0
        }?.let { pluralStringResource(Res.plurals.crop_sheet_plantings, it, it.toWholeNumber()) },
    )
    return stringResource(Res.string.rename_name_body, parts.joinToString(stringResource(Res.string.rename_and)))
}
