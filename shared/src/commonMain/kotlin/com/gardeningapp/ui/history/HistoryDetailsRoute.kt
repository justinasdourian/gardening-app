package com.gardeningapp.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.bed_in_garden
import com.gardeningapp.shared.resources.rename_crop_taken
import com.gardeningapp.shared.resources.rename_name_title
import com.gardeningapp.shared.resources.rename_variety_taken
import com.gardeningapp.ui.components.MessageHost
import com.gardeningapp.ui.components.RenameDialog
import com.gardeningapp.ui.harvests.HarvestCallbacks
import com.gardeningapp.ui.harvests.HarvestOverlay
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.notes.NotesEditorRoute
import org.jetbrains.compose.resources.stringResource

private enum class Renaming { Crop, Variety }

/**
 * One planting's details wired to its view model, with the notes editor or a rename over them when open.
 * [onOpenPacket] opens the sheet of the packet a planting came from.
 */
@Composable
fun HistoryDetailsRoute(
    plantingId: Long,
    onBack: () -> Unit,
    onOpenPacket: (packetId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryDetailsViewModel = viewModel(
        key = "history-details-$plantingId",
        factory = HistoryDetailsViewModel.factory(LocalAppContainer.current, plantingId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    var isEditingNotes by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf<Renaming?>(null) }
    val currentOnBack by rememberUpdatedState(onBack)
    val isGone = state.isLoaded && state.entry == null
    LaunchedEffect(isGone) {
        if (isGone) currentOnBack()
    }
    val harvestCallbacks = remember(viewModel) { HarvestCallbacks.of(viewModel.harvests) }
    val isHarvestOpen = state.harvestSheet != HarvestSheet.None
    HistoryDetailsScreen(
        entry = shownEntry(state),
        today = state.today,
        onBack = onBack,
        onNotesClick = { isEditingNotes = true },
        modifier = modifier,
        seedPacket = state.seedPacket,
        onOpenPacket = { state.seedPacket?.let { onOpenPacket(it.id) } },
        onRenameCrop = { renaming = Renaming.Crop }.takeIf { state.canRenameCrop },
        onRenameVariety = { renaming = Renaming.Variety }.takeIf { state.canRenameVariety },
        onUndoClear = viewModel::undoClear.takeIf { state.canUndoClear },
        harvests = state.harvests,
        onEditHarvest = harvestCallbacks.onEdit,
        // The sheet shows the message while it is over this screen.
        message = state.message.takeUnless { isHarvestOpen },
        onMessageDismiss = viewModel::dismissMessage,
        onUndo = viewModel::undo,
    )
    HarvestOverlay(
        sheet = state.harvestSheet,
        planting = state.entry?.planting,
        bedName = shownEntry(state)?.bedName.orEmpty(),
        harvests = state.harvests,
        today = state.today,
        callbacks = harvestCallbacks,
        message = { MessageHost(state.message, state.today, viewModel::dismissMessage, viewModel::undo) },
    )
    if (isEditingNotes) {
        NotesEditorRoute(plantingId = plantingId, onClose = { isEditingNotes = false })
    }
    RenameDialogs(
        state = state,
        renaming = renaming,
        onRenameCrop = viewModel::renameCrop,
        onRenameVariety = viewModel::renameVariety,
        onClose = { renaming = null },
    )
}

@Composable
private fun RenameDialogs(
    state: HistoryDetailsUiState,
    renaming: Renaming?,
    onRenameCrop: (name: String) -> Unit,
    onRenameVariety: (name: String) -> Unit,
    onClose: () -> Unit,
) {
    val crop = state.crop ?: return
    val planting = state.entry?.planting ?: return
    when (renaming) {
        null -> Unit

        Renaming.Crop -> RenameDialog(
            title = stringResource(Res.string.rename_name_title, crop.name),
            packetCount = crop.packets,
            plantingCount = crop.plantings,
            currentName = crop.name,
            takenNames = state.cropNames,
            takenErrorRes = Res.string.rename_crop_taken,
            onRename = {
                onClose()
                onRenameCrop(it)
            },
            onDismiss = onClose,
        )

        Renaming.Variety -> {
            val variety = state.variety ?: return
            RenameDialog(
                title = stringResource(Res.string.rename_name_title, variety.name),
                packetCount = variety.packets,
                plantingCount = variety.plantings,
                currentName = planting.variety.orEmpty(),
                takenNames = crop.varieties.map { it.name },
                takenErrorRes = Res.string.rename_variety_taken,
                onRename = {
                    onClose()
                    onRenameVariety(it)
                },
                onDismiss = onClose,
            )
        }
    }
}

/** The entry with its bed named after its garden, when there is more than one to tell apart. */
@Composable
private fun shownEntry(state: HistoryDetailsUiState): HistoryEntry? {
    val entry = state.entry ?: return null
    if (!state.isNamingGarden) return entry
    return entry.copy(bedName = stringResource(Res.string.bed_in_garden, entry.bedName, entry.gardenName))
}
