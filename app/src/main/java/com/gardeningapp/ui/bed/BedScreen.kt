package com.gardeningapp.ui.bed

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import com.gardeningapp.ui.yard.YardIcons
import com.gardeningapp.ui.yard.YardMessage
import com.gardeningapp.ui.yard.YardPreviewData

/** The share of the screen the planting form is assumed to cover, which a new planting is panned above. */
private const val FORM_SHARE = 0.55f

/** What the close-up's controls ask for. */
class BedCallbacks(
    val onBack: () -> Unit,
    val onTap: (point: BedPoint, reach: Int, target: Int) -> Unit,
    val onDrawn: (area: BedArea) -> Unit,
    val onChangeArea: (plantingId: Long, area: BedArea, isResize: Boolean) -> Unit,
    val onSelect: (plantingId: Long) -> Unit,
    val onDeselect: () -> Unit,
    val onDetailsClick: () -> Unit,
    val onClearClick: () -> Unit,
    val onNudge: (PlantingNudge) -> Unit,
    val onAddFirstOpen: () -> Unit,
    val onMessageDismiss: () -> Unit,
) {
    companion object {
        /** Does nothing. For previews and tests. */
        val None = BedCallbacks({}, { _, _, _ -> }, {}, { _, _, _ -> }, {}, {}, {}, {}, {}, {}, {})
    }
}

/**
 * One bed full screen: a header with its name and size, the bed drawn big, and the tray for the selected planting.
 * The planting sheets open over it per [BedUiState.overlay].
 */
@Composable
fun BedScreen(
    state: BedUiState,
    viewport: BedViewport,
    callbacks: BedCallbacks,
    plantingCallbacks: PlantingCallbacks,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    ShowMessage(state.message, snackbarHostState, callbacks.onMessageDismiss)
    BackHandler { if (state.selectedId != null) callbacks.onDeselect() else callbacks.onBack() }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.statusBars),
        snackbarHost = { SnackbarHost(snackbarHostState) { Snackbar(it, shape = MaterialTheme.shapes.medium) } },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            val bed = state.bed
            if (bed != null) {
                BedHeader(bed, callbacks.onBack)
                Box(modifier = Modifier.weight(1f)) {
                    BedBody(state, bed, viewport, callbacks)
                }
            }
        }
        BedOverlay(state = state, callbacks = plantingCallbacks)
    }
}

@Composable
private fun BedHeader(bed: Bed, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(YardIcons.Back, contentDescription = stringResource(R.string.bed_back))
        }
        Column(modifier = Modifier.padding(start = Spacing.Small)) {
            Text(bed.name, style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.tray_size, bed.columnCount, bed.rowCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BoxScope.BedBody(state: BedUiState, bed: Bed, viewport: BedViewport, callbacks: BedCallbacks) {
    var trayHeight by remember { mutableIntStateOf(0) }
    val selected = state.selected
    val draft = state.draftArea
    LaunchedEffect(selected?.id, draft, trayHeight, bed, viewport.size) {
        val inset = when {
            draft != null -> viewport.size.height * FORM_SHARE
            selected != null -> trayHeight.toFloat()
            else -> 0f
        }
        val area = (draft ?: selected?.area)?.let { BedAreas.toView(it, bed) }
        viewport.reveal(area, inset)
    }
    BedCanvas(
        bed = bed,
        plantings = state.plantings,
        today = state.today,
        isLoaded = state.isLoaded,
        selectedId = state.selectedId,
        draftArea = draft,
        viewport = viewport,
        callbacks = callbacks,
    )
    if (selected != null) {
        SelectedPlantingTray(
            planting = selected,
            today = state.today,
            onDetailsClick = callbacks.onDetailsClick,
            onClearClick = callbacks.onClearClick,
            onCloseClick = callbacks.onDeselect,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { trayHeight = it.height + TRAY_MARGIN_PX }
                .padding(horizontal = Spacing.Medium, vertical = Spacing.Large),
        )
    }
}

/** Space kept between the tray and what is panned above it. */
private const val TRAY_MARGIN_PX = 16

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
private fun BedScreenPreview() {
    val bed = YardPreviewData.beds.first()
    GardenTheme {
        BedScreen(
            state = BedUiState(
                isLoaded = true,
                bed = bed,
                plantings = YardPreviewData.state.plantings.getValue(bed.id),
                today = YardPreviewData.today,
            ),
            viewport = BedViewport(),
            callbacks = BedCallbacks.None,
            plantingCallbacks = PlantingCallbacks.None,
        )
    }
}
