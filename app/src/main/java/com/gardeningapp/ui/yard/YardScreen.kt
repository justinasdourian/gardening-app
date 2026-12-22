package com.gardeningapp.ui.yard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.coroutines.launch

private val EmptyYardSideMargin = 32.dp
private val FitAllButtonWidth = 48.dp

/** Room kept between the new bed's outline and the edge of the map or the panel when panning it into view. */
private val OutlineMargin = 16.dp

/** The home screen: the yard map, its controls, and whichever sheet or dialog [YardUiState] calls for.
 * While [YardUiState.isWelcoming] the header gives way to the first-launch welcome, which plays per [welcomeStart]. */
@Composable
fun YardScreen(
    state: YardUiState,
    onMessageDismiss: () -> Unit,
    editCallbacks: BedEditCallbacks,
    plantingCallbacks: PlantingMapCallbacks,
    overlayCallbacks: YardOverlayCallbacks,
    sheetCallbacks: PlantingCallbacks,
    modifier: Modifier = Modifier,
    welcomeStart: WelcomeStart = WelcomeStart.ShowEnd,
) {
    val viewport = rememberSaveable(saver = YardViewport.Saver) { YardViewport() }
    val snackbarHostState = remember { SnackbarHostState() }
    ShowMessage(state.message, snackbarHostState, onMessageDismiss)
    var trayHeight by remember { mutableStateOf(0.dp) }
    var formTop by remember { mutableStateOf<Float?>(null) }
    BackHandler(enabled = state.selected != null || state.newPlanting != null) { plantingCallbacks.onDeselect() }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // The header runs under the status bar and keeps its own text clear of it.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.statusBars),
        snackbarHost = { YardSnackbarHost(snackbarHostState, state, trayHeight) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!state.isWelcoming) YardHeader(state, onDoneClick = editCallbacks.onFinishEditing)
            Box(modifier = Modifier.weight(1f)) {
                YardMap(
                    state = state,
                    viewport = viewport,
                    editCallbacks = editCallbacks,
                    plantingCallbacks = plantingCallbacks,
                )
                MapOverlays(state, viewport, editCallbacks, welcomeStart) { trayHeight = it }
                PlantingTrays(state, viewport, plantingCallbacks, formTop) { trayHeight = it }
            }
        }
        // Sheets and dialogs open in their own windows, so where they sit in the tree doesn't matter.
        YardOverlay(
            state = state,
            callbacks = overlayCallbacks,
            sheetCallbacks = sheetCallbacks,
            onFormTopChange = { formTop = it },
        )
    }
}

/** What floats over the map: the empty-yard invitation, the fit button, the edit tray or the add-a-bed panel. */
@Composable
private fun BoxScope.MapOverlays(
    state: YardUiState,
    viewport: YardViewport,
    editCallbacks: BedEditCallbacks,
    welcomeStart: WelcomeStart,
    onTrayHeightChange: (Dp) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val editingBed = state.editingBed
    state.highlightedBed?.let { bed ->
        HighlightOverlay(bed, remaining = state.cropCount(bed.id), viewport, editCallbacks)
    }
    val addFromMiddle = { editCallbacks.onStartAdding(viewport.centerCell()) }
    state.adding?.let { AddingPanel(state, it, viewport, editCallbacks, onTrayHeightChange) }
    when {
        state.adding != null -> Unit

        state.isWelcoming && state.beds.isEmpty() -> WelcomeYard(welcomeStart, addFromMiddle)

        state.isLoaded && state.beds.isEmpty() -> EmptyYard(
            onAddBedClick = addFromMiddle,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = EmptyYardSideMargin),
        )

        editingBed != null -> BedEditTray(
            bed = editingBed,
            counts = state.countsFor(editingBed),
            onRotateClick = editCallbacks.onRotate,
            onRenameClick = editCallbacks.onRename,
            onRemoveClick = editCallbacks.onRemove,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // Measured outside the padding, so the toast clears the margin too.
                .onSizeChanged { onTrayHeightChange(with(density) { it.height.toDp() }) }
                .padding(horizontal = Spacing.Medium, vertical = Spacing.Large),
        )

        state.beds.isNotEmpty() && !state.isTrayOpen -> FitAllButton(
            onClick = {
                state.beds.bounds()?.let {
                    scope.launch { viewport.animateToFit(it, YardViewport.FIT_ALL_MARGIN_FEET) }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Spacing.Large, bottom = Spacing.Large),
        )
    }
}

/**
 * The add-a-bed panel at the bottom of the map. It is part of the map, not a sheet, so drags above it still
 * reach the map. Opening it and resizing the outline pan the outline above the panel if it would be hidden.
 */
@Composable
private fun BoxScope.AddingPanel(
    state: YardUiState,
    adding: YardMode.Adding,
    viewport: YardViewport,
    editCallbacks: BedEditCallbacks,
    onHeightChange: (Dp) -> Unit,
) {
    val density = LocalDensity.current
    var panelHeight by remember { mutableIntStateOf(0) }
    BackHandler(onBack = editCallbacks.onCancelAdding)
    LaunchedEffect(adding.rowCount, adding.columnCount, panelHeight > 0) {
        if (panelHeight > 0) {
            val margin = with(density) { OutlineMargin.toPx() }
            viewport.animateIntoView(adding.footprint, bottomInset = panelHeight + margin, margin = margin)
        }
    }
    AddBedPanel(
        adding = adding,
        canAdd = state.canAddBedHere,
        onSizeChange = editCallbacks.onResizeAdding,
        onConfirm = editCallbacks.onConfirmAdding,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .onSizeChanged {
                panelHeight = it.height
                onHeightChange(with(density) { it.height.toDp() })
            }
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Large),
    )
}

/** The toast, kept above the edit tray or add-a-bed panel and beside the fit button so it covers neither. */
@Composable
private fun YardSnackbarHost(hostState: SnackbarHostState, state: YardUiState, trayHeight: Dp) {
    val hasPanel = state.isTrayOpen || state.adding != null
    val hasFitAllButton = !hasPanel && state.beds.isNotEmpty()
    SnackbarHost(
        hostState = hostState,
        modifier = Modifier.padding(
            end = if (hasFitAllButton) FitAllButtonWidth + Spacing.Large else 0.dp,
            bottom = if (hasPanel) trayHeight else 0.dp,
        ),
    ) { Snackbar(it, shape = MaterialTheme.shapes.medium) }
}

/** The banner for a bed whose crops are outlined, and the zoom that frames the bed the moment it appears. */
@Composable
private fun BoxScope.HighlightOverlay(
    bed: Bed,
    remaining: Int,
    viewport: YardViewport,
    editCallbacks: BedEditCallbacks,
) {
    LaunchedEffect(bed.id) { viewport.animateToFit(bed.footprint) }
    HighlightBanner(
        bedName = bed.name,
        remaining = remaining,
        onRemoveClick = editCallbacks.onRemove,
        onDismissClick = editCallbacks.onStopHighlighting,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
    )
}

/** Shows [message] in the snackbar, then reports it shown. */
@Composable
private fun ShowMessage(message: YardMessage?, snackbarHostState: SnackbarHostState, onMessageDismiss: () -> Unit) {
    val text = message?.let { stringResource(it.textRes, it.argument.orEmpty()) }
    val currentDismiss by rememberUpdatedState(onMessageDismiss)
    LaunchedEffect(text) {
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            currentDismiss()
        }
    }
    // Leaving the screen cancels the wait above, and the message would show again on the way back.
    DisposableEffect(Unit) {
        onDispose { currentDismiss() }
    }
}

@Preview
@Composable
private fun YardScreenPreview() {
    GardenTheme {
        YardScreen(
            state = YardPreviewData.state,
            onMessageDismiss = {},
            editCallbacks = BedEditCallbacks.None,
            plantingCallbacks = PlantingMapCallbacks.None,
            overlayCallbacks = YardOverlayCallbacks.None,
            sheetCallbacks = PlantingCallbacks.None,
        )
    }
}

@Preview
@Composable
private fun EditingYardScreenPreview() {
    GardenTheme {
        YardScreen(
            state = YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 2)),
            onMessageDismiss = {},
            editCallbacks = BedEditCallbacks.None,
            plantingCallbacks = PlantingMapCallbacks.None,
            overlayCallbacks = YardOverlayCallbacks.None,
            sheetCallbacks = PlantingCallbacks.None,
        )
    }
}

@Preview
@Composable
private fun EmptyYardScreenPreview() {
    GardenTheme {
        YardScreen(
            state = YardUiState(isLoaded = true, today = YardPreviewData.today),
            onMessageDismiss = {},
            editCallbacks = BedEditCallbacks.None,
            plantingCallbacks = PlantingMapCallbacks.None,
            overlayCallbacks = YardOverlayCallbacks.None,
            sheetCallbacks = PlantingCallbacks.None,
        )
    }
}
