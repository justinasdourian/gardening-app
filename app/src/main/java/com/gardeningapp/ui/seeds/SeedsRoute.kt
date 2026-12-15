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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.R
import com.gardeningapp.ui.history.HistoryDetailsRoute
import com.gardeningapp.ui.scan.ScanRoute
import com.gardeningapp.ui.scan.ScanStep
import com.gardeningapp.ui.scan.ScanViewModel
import com.gardeningapp.ui.scan.hasCamera
import com.gardeningapp.ui.scan.isCameraAllowed
import kotlinx.coroutines.delay

private const val TOAST_MILLIS = 3_600L

/**
 * The Seeds tab: the list, or the Add or Edit packet form opened from it. [requestedEditId], when set, opens
 * that packet in the Edit form, and [onRequestClear] says it is open and so clears the request.
 * [onFormOpenChange] says whether the form is open, so the shell can hide the tab bar under it.
 */
@Composable
fun SeedsRoute(
    onFormOpenChange: (Boolean) -> Unit,
    requestedEditId: Long?,
    onRequestClear: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeedsViewModel = viewModel(factory = SeedsViewModel.Factory),
    scanViewModel: ScanViewModel = viewModel(factory = ScanViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scan by scanViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val canScan = remember(context) { context.hasCamera() }
    val isCameraOpen = scan.step != ScanStep.Closed
    var isFormOpen by rememberSaveable { mutableStateOf(false) }
    // Each open gets its own form view model, so a closed form never comes back half filled.
    var formCount by rememberSaveable { mutableIntStateOf(0) }
    var cropToAdd by rememberSaveable { mutableStateOf("") }
    var packetToEdit by rememberSaveable { mutableStateOf<Long?>(null) }
    var toast by remember { mutableStateOf<SavedPacket?>(null) }
    var openPacketId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openCropId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openPlantingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletedName by remember { mutableStateOf<String?>(null) }
    var renamedTo by remember { mutableStateOf<String?>(null) }
    val currentOnFormOpenChange by rememberUpdatedState(onFormOpenChange)
    LaunchedEffect(isFormOpen, isCameraOpen) { currentOnFormOpenChange(isFormOpen || isCameraOpen) }
    val openForm = { crop: String, packetId: Long? ->
        cropToAdd = crop
        packetToEdit = packetId
        formCount++
        isFormOpen = true
    }
    LaunchedEffect(scan.result?.id) { if (scan.result != null && !isFormOpen) openForm("", null) }
    val currentOnRequestClear by rememberUpdatedState(onRequestClear)
    LaunchedEffect(requestedEditId) {
        if (requestedEditId != null) {
            openPlantingId = null
            openCropId = null
            openPacketId = null
            scanViewModel.discard()
            openForm("", requestedEditId)
            currentOnRequestClear()
        }
    }
    val listState = rememberSaveableStateHolder()
    BackHandler(enabled = openPlantingId != null) { openPlantingId = null }
    val plantingId = openPlantingId
    if (plantingId != null) {
        HistoryDetailsRoute(
            plantingId = plantingId,
            onBack = { openPlantingId = null },
            onOpenPacket = {
                openPlantingId = null
                openCropId = null
                openPacketId = it
            },
            modifier = modifier,
        )
    } else if (isCameraOpen) {
        ScanRoute(
            toast = toast?.takeIf { it.isScanningAnother }?.let { savedPacketMessage(it) },
            onTypeIn = {
                scanViewModel.discard()
                if (!isFormOpen) openForm("", null)
            },
            modifier = modifier,
        )
    } else if (isFormOpen) {
        PacketFormRoute(
            initialCrop = cropToAdd,
            packetId = packetToEdit,
            formKey = formCount,
            onClose = {
                toast = null
                isFormOpen = false
                scanViewModel.discard()
            },
            toast = toast?.takeIf { it.isAddingAnother }?.let { savedPacketMessage(it) },
            onSaveAndAddAnother = {
                toast = it
                scanViewModel.discard()
            },
            onSave = {
                toast = it
                isFormOpen = false
                scanViewModel.discard()
            },
            scan = scan.result,
            onSaveAndScanAnother = {
                toast = it
                isFormOpen = false
                scanViewModel.start(context.isCameraAllowed())
            },
            onScanToFill = { scanViewModel.start(context.isCameraAllowed()) }.takeIf { canScan },
            onRetake = { scanViewModel.retake(it, context.isCameraAllowed()) },
            onScanAgain = { scanViewModel.scanAgain(context.isCameraAllowed()) },
            modifier = modifier,
        )
    } else {
        listState.SaveableStateProvider("list") {
            SeedsScreen(
                state = state,
                onQueryChange = viewModel::updateQuery,
                onAddPacket = { openForm(it, null) },
                canScan = canScan,
                onScan = { scanViewModel.start(context.isCameraAllowed()) },
                onOpenPacket = { openPacketId = it },
                onOpenCrop = { openCropId = it },
                toast = renamedTo?.let { stringResource(R.string.packet_renamed_everywhere, it) }
                    ?: deletedName?.let { stringResource(R.string.packet_deleted, it) }
                    ?: toast?.takeUnless { it.isAddingAnother || it.isScanningAnother }
                        ?.let { savedPacketMessage(it) },
                modifier = modifier,
            )
        }
    }
    // A sheet stays closed while a planting's details are open, and is back when they close.
    openPacketId?.takeIf { plantingId == null }?.let { id ->
        PacketSheetRoute(
            packetId = id,
            onDismiss = { openPacketId = null },
            onDelete = { deletedName = it },
            onOpenPlanting = { openPlantingId = it },
            onEdit = {
                openPacketId = null
                openForm("", id)
            },
        )
    }
    openCropId?.takeIf { plantingId == null }?.let { id ->
        CropSheetRoute(
            cropId = id,
            onDismiss = { openCropId = null },
            onCropRename = { renamedTo = it },
            onOpenPacket = {
                openCropId = null
                openPacketId = it
            },
            onOpenPlanting = { openPlantingId = it },
        )
    }
    toast?.let { saved -> LaunchedEffect(saved) { delay(TOAST_MILLIS).also { toast = null } } }
    deletedName?.let { name -> LaunchedEffect(name) { delay(TOAST_MILLIS).also { deletedName = null } } }
    renamedTo?.let { name -> LaunchedEffect(name) { delay(TOAST_MILLIS).also { renamedTo = null } } }
}

@Composable
private fun savedPacketMessage(saved: SavedPacket): String = when {
    saved.isRenamedEverywhere -> stringResource(R.string.packet_renamed_everywhere, saved.name)

    saved.isScanningAnother && saved.year != null ->
        stringResource(R.string.packet_saved_year_scan_next, saved.name, saved.year.toString())

    saved.isScanningAnother -> stringResource(R.string.packet_saved_scan_next, saved.name)

    saved.isEdit && saved.year != null -> stringResource(R.string.packet_saved_year, saved.name, saved.year.toString())

    saved.isEdit -> stringResource(R.string.packet_saved, saved.name)

    saved.isAddingAnother && saved.year != null ->
        stringResource(R.string.packet_saved_year_add_next, saved.name, saved.year.toString())

    saved.isAddingAnother -> stringResource(R.string.packet_saved_add_next, saved.name)

    saved.year == null -> stringResource(R.string.packet_added, saved.name)

    else -> stringResource(R.string.packet_added_year, saved.name, saved.year.toString())
}
