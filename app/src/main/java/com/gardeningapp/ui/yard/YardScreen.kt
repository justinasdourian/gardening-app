package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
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
    overlayCallbacks: YardOverlayCallbacks,
    modifier: Modifier = Modifier,
) {
    val viewport = rememberSaveable(saver = YardViewport.Saver) { YardViewport() }
    val scope = rememberCoroutineScope()
    val hasBeds = state.beds.isNotEmpty()
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = { if (hasBeds) AddBedButton(onClick = onAddBedClick) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            YardHeader(state)
            Box(modifier = Modifier.weight(1f)) {
                YardMap(
                    beds = state.beds,
                    plantings = state.plantings,
                    today = state.today,
                    selectedSquare = state.selectedSquare,
                    viewport = viewport,
                    onSquareClick = onSquareClick,
                )
                if (state.isLoaded && !hasBeds) {
                    EmptyYard(
                        onAddBedClick = onAddBedClick,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = EmptyYardSideMargin),
                    )
                }
                if (hasBeds) {
                    ZoomControls(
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
        }
        // Sheets and dialogs open in their own windows, so where they sit in the tree doesn't matter.
        YardOverlay(state = state, callbacks = overlayCallbacks, centerCell = viewport::centerCell)
    }
}

private const val ZOOM_STEP = 1.5f

@Composable
private fun YardHeader(state: YardUiState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Medium),
    ) {
        Text(text = stringResource(R.string.yard_title), style = MaterialTheme.typography.titleLarge)
        Text(
            text = yardSummary(state),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
            overlayCallbacks = YardOverlayCallbacks.None,
        )
    }
}
