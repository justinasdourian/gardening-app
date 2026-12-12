package com.gardeningapp.ui.seeds

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The Add packet form. [formKey] gives each opening its own view model, so a closed form never returns half
 * filled. [initialCrop] starts the crop field, such as a search that found nothing.
 */
@Composable
fun PacketFormRoute(
    initialCrop: String,
    formKey: Int,
    onClose: () -> Unit,
    onSave: (SavedPacket) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PacketFormViewModel = viewModel(key = "packet-form-$formKey", factory = PacketFormViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(initialCrop) { viewModel.prefillCrop(initialCrop) }
    PacketFormScreen(
        state = state,
        onCropChange = viewModel::updateCrop,
        onVarietyChange = viewModel::updateVariety,
        onYearChange = viewModel::updateYear,
        onCountChange = viewModel::updateCount,
        onAmountChange = viewModel::updateAmount,
        onSourceChange = viewModel::updateSource,
        onNotesChange = viewModel::updateNotes,
        onSave = { viewModel.save(onSave) },
        onClose = onClose,
        modifier = modifier,
    )
}
