package com.gardeningapp.ui.gardens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.dismiss
import com.gardeningapp.shared.resources.gardens_full_body
import com.gardeningapp.shared.resources.gardens_full_title
import com.gardeningapp.shared.resources.reminder_save
import com.gardeningapp.shared.resources.settings_zone
import com.gardeningapp.ui.components.ZoneCallbacks
import com.gardeningapp.ui.components.ZoneSheet
import org.jetbrains.compose.resources.stringResource

/**
 * The sheets and dialogs for her gardens, over whichever screen opened them. [isFromSettings] is true while that is
 * Settings.
 */
@Composable
fun GardensRoute(viewModel: GardensViewModel, isFromSettings: Boolean, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (state.sheet) {
        GardenSheet.None -> Unit

        GardenSheet.List -> GardenListSheet(
            state = state,
            isOnMap = !isFromSettings,
            onPick = viewModel::switchTo,
            onEdit = viewModel::openEdit,
            onAdd = viewModel::openAdd,
            onDismiss = viewModel::close,
            modifier = modifier,
        )

        is GardenSheet.Add, is GardenSheet.Edit -> GardenFormSheet(
            state = state,
            onNameChange = viewModel::setName,
            onChangeZone = viewModel::editZone,
            onSave = { viewModel.save(isFromSettings) },
            onRemove = viewModel::askRemove,
            onDismiss = viewModel::close,
            modifier = modifier,
        )
    }
    state.zoneForm?.let {
        ZoneSheet(
            title = stringResource(Res.string.settings_zone),
            buttonText = stringResource(Res.string.reminder_save),
            form = it,
            callbacks = ZoneCallbacks(
                onZipChange = viewModel.zoneEditor::changeZip,
                onPickerOpen = viewModel.zoneEditor::openPicker,
                onPick = viewModel.zoneEditor::pick,
                onPickerClose = viewModel.zoneEditor::closePicker,
                onSave = { viewModel.zoneEditor.save() },
                onDismiss = viewModel.zoneEditor::close,
            ),
        )
    }
    when (val dialog = state.dialog) {
        GardenDialog.None -> Unit

        GardenDialog.Full -> AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = { Text(stringResource(Res.string.gardens_full_title)) },
            text = { Text(stringResource(Res.string.gardens_full_body)) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissDialog) { Text(stringResource(Res.string.dismiss)) }
            },
        )

        is GardenDialog.Remove -> RemoveGardenDialog(
            removal = dialog.removal,
            onDeletesHistoryChange = viewModel::setDeletesHistory,
            onConfirm = viewModel::confirmRemove,
            onKeep = viewModel::dismissDialog,
        )
    }
}
