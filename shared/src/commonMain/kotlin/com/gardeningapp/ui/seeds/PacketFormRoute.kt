package com.gardeningapp.ui.seeds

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_form_discard_confirm
import com.gardeningapp.shared.resources.packet_form_discard_edit_title
import com.gardeningapp.shared.resources.packet_form_discard_keep
import com.gardeningapp.shared.resources.packet_form_discard_title
import com.gardeningapp.ui.components.BackHandler
import com.gardeningapp.ui.scan.PacketSide
import com.gardeningapp.ui.scan.ScanResult
import org.jetbrains.compose.resources.stringResource

/**
 * The Add packet form, or with a [packetId] the Edit packet form. [formKey] gives each opening its own view model, so a closed form never returns half
 * filled. [initialCrop] starts the crop field, such as a search that found nothing. Closing a form with typed
 * input asks first. [onSave] is called after each save; the form stays open after Save and add another, which
 * [canAddAnother] can turn off.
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
    onSaveAndScanAnother: (SavedPacket) -> Unit = {},
    onScanToFill: (() -> Unit)? = null,
    canAddAnother: Boolean = true,
    viewModel: PacketFormViewModel = viewModel(
        key = "packet-form-$formKey",
        factory = PacketFormViewModel.factory(LocalAppContainer.current, packetId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isDiscardAsked by rememberSaveable { mutableStateOf(false) }
    var isMatchListOpen by rememberSaveable { mutableStateOf(false) }
    var openMatchId by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(initialCrop) { if (packetId == null) viewModel.prefillCrop(initialCrop) }
    // Scan to fill waits for the packet to be read, which decides what is blank.
    LaunchedEffect(scan?.id, state.cropName.isNotEmpty()) {
        scan?.let { viewModel.applyScan(it.scanned, it.id, onlyBlank = packetId != null) }
    }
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
        onSaveAndAddAnother = {
            // After a scan the next packet is scanned too, on a fresh form.
            if (state.scanReport != null) {
                viewModel.save { onSaveAndScanAnother(it.copy(isScanningAnother = true)) }
            } else {
                viewModel.saveAndAddAnother(onSaveAndAddAnother)
            }
        },
        onClose = requestClose,
        toast = toast,
        modifier = modifier,
        canAddAnother = canAddAnother,
        scanHeader = {
            val report = state.scanReport
            val added = state.added
            when {
                scan != null && report != null -> ScanSummary(scan.thumbnails, report, onRetake, onScanAgain)
                added != null -> ScanFilledLine(added.filledCount())
                packetId != null && onScanToFill != null -> ScanToFillRow(onScanToFill)
            }
        },
        onOpenMatches = {
            val only = state.matches.singleOrNull()
            if (only != null) openMatchId = only.id else isMatchListOpen = true
        },
    )
    // The list waits under an opened packet, and is back when that closes.
    if (isMatchListOpen && openMatchId == null) {
        MatchingPacketsSheet(
            packets = state.matches,
            onOpenPacket = { openMatchId = it },
            onDismiss = { isMatchListOpen = false },
        )
    }
    openMatchId?.let { id ->
        // Read-only, so nothing in the sheet can leave the form and lose it.
        PacketSheetRoute(
            packetId = id,
            onDismiss = { openMatchId = null },
            onDelete = {},
            onOpenPlanting = {},
            onEdit = {},
            isReadOnly = true,
        )
    }
    state.scopePrompt?.let { prompt ->
        VarietyScopeDialog(
            prompt = prompt,
            onEverywhere = { viewModel.chooseScope(isEverywhere = true, onSaved = onSave) },
            onJustThisPacket = { viewModel.chooseScope(isEverywhere = false, onSaved = onSave) },
            onDismiss = viewModel::dismissScope,
        )
    }
    if (isDiscardAsked) {
        val title =
            if (state.isEditing) Res.string.packet_form_discard_edit_title else Res.string.packet_form_discard_title
        AlertDialog(
            onDismissRequest = { isDiscardAsked = false },
            title = { Text(stringResource(title)) },
            dismissButton = {
                TextButton(onClick = { isDiscardAsked = false }) {
                    Text(stringResource(Res.string.packet_form_discard_keep))
                }
            },
            confirmButton = {
                TextButton(onClick = onClose) { Text(stringResource(Res.string.packet_form_discard_confirm)) }
            },
        )
    }
}
