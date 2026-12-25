package com.gardeningapp.ui.seeds

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.rename_crop_taken
import com.gardeningapp.shared.resources.rename_name_title
import com.gardeningapp.ui.components.RenameDialog
import org.jetbrains.compose.resources.stringResource

/**
 * The sheet for crop [cropId]. [onCropRename] is called with the new name after a rename. [onOpenPacket] and
 * [onOpenPlanting] open a variety's newest packet, or its newest planting when it has no packet.
 */
@Composable
fun CropSheetRoute(
    cropId: Long,
    onDismiss: () -> Unit,
    onCropRename: (name: String) -> Unit,
    onOpenPacket: (packetId: Long) -> Unit,
    onOpenPlanting: (plantingId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CropSheetViewModel = viewModel(
        key = "crop-sheet-$cropId",
        factory = CropSheetViewModel.factory(LocalAppContainer.current, cropId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isRenaming by rememberSaveable { mutableStateOf(false) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(state.isGone) { if (state.isGone) currentOnDismiss() }
    val details = state.details ?: return
    CropSheet(
        details = details,
        onRename = { isRenaming = true },
        onOpenPacket = onOpenPacket,
        onOpenPlanting = onOpenPlanting,
        onDismiss = onDismiss,
        modifier = modifier,
    )
    if (isRenaming) {
        RenameDialog(
            title = stringResource(Res.string.rename_name_title, details.name),
            packetCount = details.packets,
            plantingCount = details.plantings,
            currentName = details.name,
            takenNames = state.cropNames,
            takenErrorRes = Res.string.rename_crop_taken,
            onRename = { name ->
                isRenaming = false
                viewModel.rename(name) { onCropRename(name) }
            },
            onDismiss = { isRenaming = false },
        )
    }
}
