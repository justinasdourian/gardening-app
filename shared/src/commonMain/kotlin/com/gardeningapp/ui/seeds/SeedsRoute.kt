package com.gardeningapp.ui.seeds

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_added
import com.gardeningapp.shared.resources.packet_added_year
import com.gardeningapp.shared.resources.packet_deleted
import com.gardeningapp.shared.resources.packet_renamed_everywhere
import com.gardeningapp.shared.resources.packet_saved
import com.gardeningapp.shared.resources.packet_saved_year
import com.gardeningapp.ui.components.BackHandler
import com.gardeningapp.ui.components.HideTabBarWhile
import com.gardeningapp.ui.history.HistoryDetailsRoute
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private const val TOAST_MILLIS = 3_600L

/**
 * The Seeds tab: the list, or the Add or Edit packet form opened from it. [requestedEditId], when set, opens
 * that packet in the Edit form, and [onRequestClear] says it is open and so clears the request.
 * [onTabBarHiddenProvide] lets the shell ask whether the form or camera is open, to
 * hide the tab bar under it.
 */
@Composable
fun SeedsRoute(
    onTabBarHiddenProvide: (() -> Boolean) -> Unit,
    requestedEditId: Long?,
    onRequestClear: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeedsViewModel = viewModel(factory = SeedsViewModel.factory(LocalAppContainer.current)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scanner = LocalAppContainer.current.scanning?.rememberScanner()
    val canScan = scanner?.canScan == true
    val isCameraOpen = scanner?.isOpen == true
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
    HideTabBarWhile(onTabBarHiddenProvide) { isFormOpen || scanner?.isOpen == true }
    val openForm = { crop: String, packetId: Long? ->
        cropToAdd = crop
        packetToEdit = packetId
        formCount++
        isFormOpen = true
    }
    LaunchedEffect(scanner?.result?.id) { if (scanner?.result != null && !isFormOpen) openForm("", null) }
    val currentOnRequestClear by rememberUpdatedState(onRequestClear)
    LaunchedEffect(requestedEditId) {
        if (requestedEditId != null) {
            openPlantingId = null
            openCropId = null
            openPacketId = null
            scanner?.discard()
            openForm("", requestedEditId)
            currentOnRequestClear()
        }
    }
    val listState = rememberSaveableStateHolder()
    BackHandler(isEnabled = openPlantingId != null) { openPlantingId = null }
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
    } else if (scanner != null && isCameraOpen) {
        scanner.Camera(
            toast = toast?.takeIf { it.isScanningAnother }?.let { savedPacketMessage(it) },
            onTypeIn = {
                scanner.discard()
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
                scanner?.discard()
            },
            toast = toast?.takeIf { it.isAddingAnother }?.let { savedPacketMessage(it) },
            onSaveAndAddAnother = {
                toast = it
                scanner?.discard()
            },
            onSave = {
                toast = it
                isFormOpen = false
                scanner?.discard()
            },
            scan = scanner?.result,
            onSaveAndScanAnother = {
                toast = it
                isFormOpen = false
                scanner?.start()
            },
            onScanToFill = { scanner?.start() ?: Unit }.takeIf { canScan },
            onRetake = { scanner?.retake(it) },
            onScanAgain = { scanner?.scanAgain() },
            modifier = modifier,
        )
    } else {
        listState.SaveableStateProvider("list") {
            SeedsScreen(
                state = state,
                onQueryChange = viewModel::updateQuery,
                onAddPacket = { openForm(it, null) },
                canScan = canScan,
                onScan = { scanner?.start() },
                onOpenPacket = { openPacketId = it },
                onOpenCrop = { openCropId = it },
                toast = renamedTo?.let { stringResource(Res.string.packet_renamed_everywhere, it) }
                    ?: deletedName?.let { stringResource(Res.string.packet_deleted, it) }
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
private fun savedPacketMessage(saved: SavedPacket): String {
    val isSaved = saved.isScanningAnother || saved.isEdit || saved.isAddingAnother
    return when {
        saved.isRenamedEverywhere -> stringResource(Res.string.packet_renamed_everywhere, saved.name)
        isSaved && saved.year != null -> stringResource(Res.string.packet_saved_year, saved.name, saved.year.toString())
        isSaved -> stringResource(Res.string.packet_saved, saved.name)
        saved.year == null -> stringResource(Res.string.packet_added, saved.name)
        else -> stringResource(Res.string.packet_added_year, saved.name, saved.year.toString())
    }
}
