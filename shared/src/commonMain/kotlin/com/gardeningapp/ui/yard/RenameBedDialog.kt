package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.add_bed_name
import com.gardeningapp.shared.resources.cancel
import com.gardeningapp.shared.resources.rename_body
import com.gardeningapp.shared.resources.rename_save
import com.gardeningapp.shared.resources.rename_title
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.keepInViewWhileFocused
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Asks for a new name for a bed. */
@Composable
fun RenameBedDialog(
    name: String,
    errorRes: StringResource?,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = modifier,
        title = { Text(stringResource(Res.string.rename_title)) },
        text = {
            val scroll = rememberScrollState()
            // Scrolls, or a field crashes where the keyboard leaves the dialog too little height for it.
            Column(
                modifier = Modifier.verticalScroll(scroll),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Spacing.Medium),
            ) {
                Text(stringResource(Res.string.rename_body))
                LabeledTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = stringResource(Res.string.add_bed_name),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    isError = errorRes != null,
                    hint = errorRes?.let { stringResource(it) },
                    modifier = Modifier.fillMaxWidth().keepInViewWhileFocused(scroll),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = name.isNotBlank()) {
                Text(stringResource(Res.string.rename_save))
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Preview
@Composable
private fun RenameBedDialogPreview() {
    GardenTheme {
        RenameBedDialog(name = "Garlic bed", errorRes = null, onNameChange = {}, onConfirm = {}, onCancel = {})
    }
}
