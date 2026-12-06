package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.Planting
import com.gardeningapp.data.YardRect
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.theme.GardenTheme
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val MaxZoom = 72.dp
private val FitSideInset = 24.dp
private val FitTopInset = 44.dp

/** Room kept clear at the bottom when framing beds, for the zoom controls and the add button. */
private val FitBottomInset = 100.dp

/** The smallest rectangle holding every bed, or null for an empty yard. */
fun List<Bed>.bounds(): YardRect? = map { it.footprint }.reduceOrNull(YardRect::union)

/**
 * The to-scale yard: a dot grid with every bed drawn on it. Dragging pans, pinching zooms, and a tap on a
 * square reports it, or zooms to its bed when squares are too small to hit.
 */
@Composable
fun YardMap(
    beds: List<Bed>,
    plantings: Map<Long, Map<BedSquare, Planting>>,
    today: LocalDate,
    selectedSquare: Square?,
    viewport: YardViewport,
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bounds = beds.bounds()
    FrameBeds(bounds, viewport)
    val currentBeds by rememberUpdatedState(beds)
    val scope = rememberCoroutineScope()
    val letterZoom = with(LocalDensity.current) { LettersMinZoom.toPx() }
    val dotColor = GardenTheme.colors.mapDot
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { viewport.size = it }
            .drawBehind { drawDotGrid(viewport.zoom, viewport.offset, dotColor) }
            .pointerInput(viewport) {
                detectYardGestures(
                    onTap = { point ->
                        val hit = findHit(currentBeds, viewport.toYard(point)) ?: return@detectYardGestures
                        if (viewport.zoom < letterZoom) {
                            scope.launch { viewport.animateToFit(hit.bed.footprint) }
                        } else {
                            onSquareClick(Square(hit.bed.id, hit.square.row, hit.square.column))
                        }
                    },
                    onTransform = viewport::transformBy,
                )
            },
    ) {
        BedLayer(beds, plantings, today, selectedSquare, viewport)
    }
}

/** Keeps the zoom limits current, and frames the beds the first time there are any. */
@Composable
private fun FrameBeds(bounds: YardRect?, viewport: YardViewport) {
    val density = LocalDensity.current
    LaunchedEffect(bounds, viewport.size) {
        if (viewport.size == IntSize.Zero) return@LaunchedEffect
        if (bounds == null) {
            // An empty yard starts over: the first bed added gets framed.
            viewport.hasFitted = false
            return@LaunchedEffect
        }
        with(density) {
            val insets = Rect(FitSideInset.toPx(), FitTopInset.toPx(), FitSideInset.toPx(), FitBottomInset.toPx())
            viewport.configure(bounds, maxZoom = MaxZoom.toPx(), insets = insets)
        }
        if (!viewport.hasFitted) {
            viewport.jumpToFitAll(bounds)
            viewport.hasFitted = true
        }
    }
}

/**
 * Places one [YardBed] per bed. Zoom changes remeasure the beds; panning only moves them in the placement
 * step, so dragging the map never recomposes or remeasures anything.
 */
@Composable
private fun BedLayer(
    beds: List<Bed>,
    plantings: Map<Long, Map<BedSquare, Planting>>,
    today: LocalDate,
    selectedSquare: Square?,
    viewport: YardViewport,
) {
    Layout(
        content = {
            for (bed in beds) {
                val selected = selectedSquare?.takeIf { it.bedId == bed.id }?.let { BedSquare(it.row, it.column) }
                YardBed(bed, plantings[bed.id].orEmpty(), today, selected)
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val zoom = viewport.zoom
        val placeables = measurables.mapIndexed { index, measurable ->
            val footprint = beds[index].footprint
            measurable.measure(
                Constraints.fixed(
                    (footprint.width * zoom).roundToInt().coerceAtLeast(1),
                    (footprint.height * zoom).roundToInt().coerceAtLeast(1),
                ),
            )
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            val offset = viewport.offset
            placeables.forEachIndexed { index, placeable ->
                val footprint = beds[index].footprint
                placeable.place(
                    IntOffset(
                        (offset.x + footprint.left * zoom).roundToInt(),
                        (offset.y + footprint.top * zoom).roundToInt(),
                    ),
                )
            }
        }
    }
}
