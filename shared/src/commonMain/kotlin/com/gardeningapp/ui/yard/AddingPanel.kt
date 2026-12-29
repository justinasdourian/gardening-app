package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.components.BackHandler
import com.gardeningapp.ui.theme.Spacing

/** Room kept between the new bed's outline and the edge of the map or the panel when panning it into view. */
private val OutlineMargin = 16.dp

/** The most of the map the panel takes, so the outline always has the rest. */
private const val PANEL_SHARE = 2f / 3

/**
 * The add-a-bed panel at the bottom of the map. It is part of the map, not a sheet, so drags above it still
 * reach the map. Opening it and resizing the outline bring the whole outline above the panel, zooming out if it
 * has to. [room] is where the map is covered besides the panel.
 */
@Composable
internal fun BoxScope.AddingPanel(
    state: YardUiState,
    adding: YardMode.Adding,
    viewport: YardViewport,
    editCallbacks: BedEditCallbacks,
    room: MapRoom,
    onHeightChange: (Dp) -> Unit,
) {
    val density = LocalDensity.current
    var panelHeight by remember { mutableIntStateOf(0) }
    BackHandler(onBack = editCallbacks.onCancelAdding)
    LaunchedEffect(adding.rowCount, adding.columnCount, panelHeight > 0, viewport.size, room) {
        if (panelHeight > 0) {
            val margin = with(density) { OutlineMargin.toPx() }
            viewport.animateWholeIntoView(
                rect = adding.footprint,
                bottomInset = panelHeight + room.bottom + margin,
                margin = margin,
                topInset = room.top,
            )
        }
    }
    val maxHeight = with(density) { (viewport.size.height * PANEL_SHARE).toDp() }
    AddBedPanel(
        adding = adding,
        canAdd = state.canAddBedHere,
        onSizeChange = editCallbacks.onResizeAdding,
        onConfirm = editCallbacks.onConfirmAdding,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .heightIn(max = maxHeight)
            .onSizeChanged {
                panelHeight = it.height
                onHeightChange(with(density) { it.height.toDp() })
            }
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Large),
    )
}
