package com.gardeningapp.ui.seeds

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.R
import com.gardeningapp.ui.history.HistoryDetailsRoute
import kotlinx.coroutines.delay

private const val TOAST_MILLIS = 3_600L

/**
 * The Seeds tab: the list, or the Add or Edit packet form opened from it. [onFormOpenChange] says whether the form is
 * open, so the shell can hide the tab bar under it.
 */
@Composable
fun SeedsRoute(
    onFormOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeedsViewModel = viewModel(factory = SeedsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isFormOpen by rememberSaveable { mutableStateOf(false) }
    // Each open gets its own form view model, so a closed form never comes back half filled.
    var formCount by rememberSaveable { mutableIntStateOf(0) }
    var cropToAdd by rememberSaveable { mutableStateOf("") }
    var packetToEdit by rememberSaveable { mutableStateOf<Long?>(null) }
    var toast by remember { mutableStateOf<SavedPacket?>(null) }
    var openPacketId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openPlantingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletedName by remember { mutableStateOf<String?>(null) }
    val currentOnFormOpenChange by rememberUpdatedState(onFormOpenChange)
    LaunchedEffect(isFormOpen) { currentOnFormOpenChange(isFormOpen) }
    val listState = rememberSaveableStateHolder()
    BackHandler(enabled = openPlantingId != null) { openPlantingId = null }
    val plantingId = openPlantingId
    if (plantingId != null) {
        HistoryDetailsRoute(plantingId, onBack = { openPlantingId = null }, modifier = modifier)
    } else if (isFormOpen) {
        PacketFormRoute(
            initialCrop = cropToAdd,
            packetId = packetToEdit,
            formKey = formCount,
            onClose = {
                toast = null
                isFormOpen = false
            },
            toast = toast?.takeIf { it.isAddingAnother }?.let { savedPacketMessage(it) },
            onSaveAndAddAnother = { toast = it },
            onSave = {
                toast = it
                isFormOpen = false
            },
            modifier = modifier,
        )
    } else {
        listState.SaveableStateProvider("list") {
            SeedsScreen(
                state = state,
                onQueryChange = viewModel::updateQuery,
                onAddPacket = { crop ->
                    cropToAdd = crop
                    packetToEdit = null
                    formCount++
                    isFormOpen = true
                },
                onOpenPacket = { openPacketId = it },
                toast = deletedName?.let { stringResource(R.string.packet_deleted, it) }
                    ?: toast?.takeUnless { it.isAddingAnother }?.let { savedPacketMessage(it) },
                modifier = modifier,
            )
        }
    }
    // The sheet stays closed while a planting's details are open, and is back when they close.
    openPacketId?.takeIf { plantingId == null }?.let { id ->
        PacketSheetRoute(
            packetId = id,
            onDismiss = { openPacketId = null },
            onDelete = { deletedName = it },
            onOpenPlanting = { openPlantingId = it },
            onEdit = {
                packetToEdit = id
                openPacketId = null
                formCount++
                isFormOpen = true
            },
        )
    }
    toast?.let { saved -> LaunchedEffect(saved) { delay(TOAST_MILLIS).also { toast = null } } }
    deletedName?.let { name -> LaunchedEffect(name) { delay(TOAST_MILLIS).also { deletedName = null } } }
}

@Composable
private fun savedPacketMessage(saved: SavedPacket): String = when {
    saved.isRenamedEverywhere -> stringResource(R.string.packet_renamed_everywhere, saved.name)

    saved.isEdit && saved.year != null -> stringResource(R.string.packet_saved_year, saved.name, saved.year.toString())

    saved.isEdit -> stringResource(R.string.packet_saved, saved.name)

    saved.isAddingAnother && saved.year != null ->
        stringResource(R.string.packet_saved_year_add_next, saved.name, saved.year.toString())

    saved.isAddingAnother -> stringResource(R.string.packet_saved_add_next, saved.name)

    saved.year == null -> stringResource(R.string.packet_added, saved.name)

    else -> stringResource(R.string.packet_added_year, saved.name, saved.year.toString())
}
