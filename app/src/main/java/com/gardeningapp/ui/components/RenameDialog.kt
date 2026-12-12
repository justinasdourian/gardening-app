package com.gardeningapp.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.CropNames
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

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
    @StringRes takenErrorRes: Int,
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
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                Text(renameBody(packetCount, plantingCount))
                LabeledTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.rename_new_name),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    isError = taken != null,
                    hint = taken?.let { stringResource(takenErrorRes, it) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onRename(CropNames.clean(name)) }, enabled = canRename) {
                Text(stringResource(R.string.rename_confirm))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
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
            takenErrorRes = R.string.rename_crop_taken,
            onRename = {},
            onDismiss = {},
        )
    }
}

/** What a rename changes, such as "2 packets and 3 plantings, History included", leaving out a zero count. */
@Composable
private fun renameBody(packets: Int, plantings: Int): String {
    val parts = listOfNotNull(
        packets.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.seeds_packet_count, it, it) },
        plantings.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.crop_sheet_plantings, it, it) },
    )
    return stringResource(R.string.rename_name_body, parts.joinToString(stringResource(R.string.rename_and)))
}
