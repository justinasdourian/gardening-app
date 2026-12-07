package com.gardeningapp.ui.yard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.coroutines.launch

/** Room under the zoom controls for the add button below them. */
private val ZoomControlsBottomClearance = 88.dp
private val EmptyYardSideMargin = 32.dp

/** The home screen: the yard map, its controls, and whichever sheet or dialog [YardUiState.overlay] calls for. */
@Composable
fun YardScreen(
    state: YardUiState,
    onSquareClick: (Square) -> Unit,
    onAddBedClick: () -> Unit,
    onMessageDismiss: () -> Unit,
    editCallbacks: BedEditCallbacks,
    overlayCallbacks: YardOverlayCallbacks,
    modifier: Modifier = Modifier,
) {
    val viewport = rememberSaveable(saver = YardViewport.Saver) { YardViewport() }
    val snackbarHostState = remember { SnackbarHostState() }
    ShowMessage(state.message, snackbarHostState, onMessageDismiss)
    val editingBed = state.editingBed
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (state.beds.isNotEmpty() &&
                editingBed == null
            ) {
                AddBedButton(onClick = onAddBedClick)
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            YardHeader(state, onDoneClick = editCallbacks.onFinishEditing)
            Box(modifier = Modifier.weight(1f)) {
                YardMap(
                    beds = state.beds,
                    plantings = state.plantings,
                    today = state.today,
                    selectedSquare = state.selectedSquare,
                    mode = state.mode,
                    viewport = viewport,
                    onSquareClick = onSquareClick,
                    editCallbacks = editCallbacks,
                )
                MapOverlays(state, viewport, onAddBedClick, editCallbacks)
            }
        }
        // Sheets and dialogs open in their own windows, so where they sit in the tree doesn't matter.
        YardOverlay(state = state, callbacks = overlayCallbacks, centerCell = viewport::centerCell)
    }
}

/** What floats over the map: the empty-yard invitation, zoom controls, or the edit tray. */
@Composable
private fun BoxScope.MapOverlays(
    state: YardUiState,
    viewport: YardViewport,
    onAddBedClick: () -> Unit,
    editCallbacks: BedEditCallbacks,
) {
    val scope = rememberCoroutineScope()
    val editingBed = state.editingBed
    state.highlightedBed?.let { bed ->
        HighlightOverlay(bed, remaining = state.cropCount(bed.id), viewport, editCallbacks)
    }
    when {
        state.isLoaded && state.beds.isEmpty() -> EmptyYard(
            onAddBedClick = onAddBedClick,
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
                .padding(horizontal = Spacing.Medium, vertical = Spacing.Large),
        )

        state.beds.isNotEmpty() -> ZoomControls(
            onZoomIn = { scope.launch { viewport.animateZoomBy(ZOOM_STEP) } },
            onZoomOut = { scope.launch { viewport.animateZoomBy(1 / ZOOM_STEP) } },
            onFitAll = {
                state.beds.bounds()?.let {
                    scope.launch { viewport.animateToFit(it, YardViewport.FIT_ALL_MARGIN_FEET) }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Spacing.Large, bottom = ZoomControlsBottomClearance),
        )
    }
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

private const val ZOOM_STEP = 1.5f

@Composable
private fun YardHeader(state: YardUiState, onDoneClick: () -> Unit, modifier: Modifier = Modifier) {
    val isEditing = state.mode is YardMode.Editing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isEditing) GardenTheme.colors.editHeader else MaterialTheme.colorScheme.background)
            .padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(if (isEditing) R.string.edit_title else R.string.yard_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (isEditing) stringResource(R.string.edit_hint) else yardSummary(state),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isEditing) Button(onClick = onDoneClick) { Text(stringResource(R.string.done)) }
    }
}

/** "3 beds · 12 squares planted · 2 planned", or "No beds yet". */
@Composable
private fun yardSummary(state: YardUiState): String {
    if (state.beds.isEmpty()) {
        return stringResource(
            if (state.isLoaded) R.string.yard_no_beds else R.string.yard_loading,
        )
    }
    val parts = buildList {
        add(pluralStringResource(R.plurals.yard_bed_count, state.beds.size, state.beds.size))
        add(pluralStringResource(R.plurals.yard_planted_count, state.plantedCount, state.plantedCount))
        if (state.plannedCount >
            0
        ) {
            add(pluralStringResource(R.plurals.yard_planned_count, state.plannedCount, state.plannedCount))
        }
    }
    return parts.joinToString(stringResource(R.string.yard_summary_separator))
}

@Preview
@Composable
private fun YardScreenPreview() {
    GardenTheme {
        YardScreen(
            state = YardPreviewData.state,
            onSquareClick = {},
            onAddBedClick = {},
            onMessageDismiss = {},
            editCallbacks = BedEditCallbacks.None,
            overlayCallbacks = YardOverlayCallbacks.None,
        )
    }
}

@Preview
@Composable
private fun EditingYardScreenPreview() {
    GardenTheme {
        YardScreen(
            state = YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 2)),
            onSquareClick = {},
            onAddBedClick = {},
            onMessageDismiss = {},
            editCallbacks = BedEditCallbacks.None,
            overlayCallbacks = YardOverlayCallbacks.None,
        )
    }
}

@Preview
@Composable
private fun EmptyYardScreenPreview() {
    GardenTheme {
        YardScreen(
            state = YardUiState(isLoaded = true, today = YardPreviewData.today),
            onSquareClick = {},
            onAddBedClick = {},
            onMessageDismiss = {},
            editCallbacks = BedEditCallbacks.None,
            overlayCallbacks = YardOverlayCallbacks.None,
        )
    }
}
