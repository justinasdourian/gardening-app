package com.gardeningapp.ui.seeds

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.R
import com.gardeningapp.ui.scan.PacketSide
import com.gardeningapp.ui.scan.ScanResult

/**
 * The Add packet form, or with a [packetId] the Edit packet form. [formKey] gives each opening its own view model, so a closed form never returns half
 * filled. [initialCrop] starts the crop field, such as a search that found nothing. Closing a form with typed
 * input asks first. [onSave] is called after each save; the form stays open after Save and add another.
 */
@Composable
fun PacketFormRoute(
    initialCrop: String,
    formKey: Int,
    onClose: () -> Unit,
    onSave: (SavedPacket) -> Unit,
    onSaveAndAddAnother: (SavedPacket) -> Unit,
    toast: String?,
    modifier: Modifier = Modifier,
    packetId: Long? = null,
    scan: ScanResult? = null,
    onRetake: (PacketSide) -> Unit = {},
    onScanAgain: () -> Unit = {},
    viewModel: PacketFormViewModel = viewModel(
        key = "packet-form-$formKey",
        factory = PacketFormViewModel.factory(packetId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isDiscardAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialCrop) { if (packetId == null) viewModel.prefillCrop(initialCrop) }
    LaunchedEffect(scan?.id) { scan?.let { viewModel.applyScan(it.scanned, it.id) } }
    val requestClose = { if (viewModel.hasUnsavedInput) isDiscardAsked = true else onClose() }
    BackHandler(onBack = requestClose)
    PacketFormScreen(
        state = state,
        onCropChange = viewModel::updateCrop,
        onVarietyChange = viewModel::updateVariety,
        onYearChange = viewModel::updateYear,
        onCountChange = viewModel::updateCount,
        onAmountChange = viewModel::updateAmount,
        onSourceChange = viewModel::updateSource,
        onNotesChange = viewModel::updateNotes,
        onGrowingChange = viewModel::updateGrowing,
        onSave = { viewModel.save(onSave) },
        onSaveAndAddAnother = { viewModel.saveAndAddAnother(onSaveAndAddAnother) },
        onClose = requestClose,
        toast = toast,
        modifier = modifier,
        scanHeader = {
            val report = state.scanReport
            if (scan != null && report != null) ScanSummary(scan.thumbnails, report, onRetake, onScanAgain)
        },
    )
    state.scopePrompt?.let { prompt ->
        VarietyScopeDialog(
            prompt = prompt,
            onEverywhere = { viewModel.chooseScope(isEverywhere = true, onSaved = onSave) },
            onJustThisPacket = { viewModel.chooseScope(isEverywhere = false, onSaved = onSave) },
            onDismiss = viewModel::dismissScope,
        )
    }
    if (isDiscardAsked) {
        val title = if (state.isEditing) R.string.packet_form_discard_edit_title else R.string.packet_form_discard_title
        AlertDialog(
            onDismissRequest = { isDiscardAsked = false },
            title = { Text(stringResource(title)) },
            dismissButton = {
                TextButton(onClick = { isDiscardAsked = false }) {
                    Text(stringResource(R.string.packet_form_discard_keep))
                }
            },
            confirmButton = {
                TextButton(onClick = onClose) { Text(stringResource(R.string.packet_form_discard_confirm)) }
            },
        )
    }
}
