package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.components.excludeSystemGestures
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.math.roundToInt

/** The tallest stretch of each screen edge Android lets an app keep for itself: the system Back gesture owns the rest. */
private val GestureExclusionHeight = 200.dp
private val DraftStroke = 2.dp
private val DraftDash = 8.dp
private val DraftCorner = 3.dp

/** How much of the selection color tints the ground inside a new planting. */
private const val DRAFT_WASH_ALPHA = 0.14f

internal const val GESTURE_EXCLUSION_TAG = "gestureExclusion"

/**
 * Everything on top of the beds for plantings: the selected one's outline and handles, the new one's dashed outline,
 * the lifted one, the size readout, screen-reader nodes and the crop leaving the ground. It also keeps the system Back
 * gesture off the band of screen around the planting with handles.
 */
@Composable
internal fun PlantingLayer(
    state: YardUiState,
    viewport: YardViewport,
    areaDrag: AreaDragSession,
    liftSession: LiftSession,
    motion: PlantingMotion,
    callbacks: PlantingMapCallbacks,
    modifier: Modifier = Modifier,
) {
    val new = state.newPlanting
    val selected = state.selected
    val bed = (new?.bedId ?: selected?.bedId)?.let(state::bedById)
    val saved = new?.area ?: selected?.area
    val lift = liftSession.lift
    Box(modifier = modifier.fillMaxSize()) {
        if (lift != null) {
            val box = { viewport.pixelsOf(liftSession.box() ?: lift.box) }
            LiftedPlanting(state, lift, liftSession, viewport)
            val dropBed = lift.bed?.takeIf { lift.fits && it.id != lift.target.bed.id }
            if (!lift.isReturning) {
                val shown = BedAreas.toView(lift.area, lift.bed ?: lift.target.bed)
                SizeReadout(shown, box, bedName = dropBed?.name)
            }
            BackGestureExclusion(box)
        } else if (bed != null && saved != null) {
            val box = { viewport.pixelsOf(bed, areaDrag.drag?.area ?: saved) }
            Selection(box, isNew = new != null)
            (areaDrag.drag?.area ?: saved.takeIf { new != null })?.let { SizeReadout(BedAreas.toView(it, bed), box) }
            BackGestureExclusion(box)
        }
        if (state.mode.showsPlantingNodes) PlantingNodes(state, viewport, callbacks)
        motion.changes.cleared?.let { cleared ->
            state.bedById(cleared.bedId)?.let { DepartingCrop(motion, viewport, viewport.size, it) }
        }
    }
}

private val YardMode.showsPlantingNodes: Boolean
    get() = this !is YardMode.Adding && this !is YardMode.Editing

@Composable
private fun Selection(box: () -> Rect, isNew: Boolean, modifier: Modifier = Modifier) {
    val color = GardenTheme.colors.selectedSquare
    Spacer(
        modifier = modifier.fillMaxSize().drawBehind {
            val rect = box()
            if (isNew) drawDraftOutline(rect, color) else drawAreaOutline(rect.topLeft, rect.size, color)
            drawSelectionHandles(rect, color)
        },
    )
}

/** Outlines a planting about to be added: a dashed edge on a light wash of [color]. */
private fun DrawScope.drawDraftOutline(rect: Rect, color: Color) {
    val stroke = DraftStroke.toPx()
    val corner = CornerRadius(DraftCorner.toPx())
    drawRoundRect(color.copy(alpha = DRAFT_WASH_ALPHA), rect.topLeft, rect.size, corner)
    drawRoundRect(
        color = color,
        topLeft = rect.topLeft + Offset(stroke / 2, stroke / 2),
        size = Size(rect.width - stroke, rect.height - stroke),
        cornerRadius = corner,
        style = Stroke(
            stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(DraftDash.toPx(), DraftDash.toPx())),
        ),
    )
}

/** An invisible full-width band level with [box] that the system Back gesture leaves to the map. */
@Composable
private fun BackGestureExclusion(box: () -> Rect, modifier: Modifier = Modifier) {
    val heightPx = with(LocalDensity.current) { GestureExclusionHeight.toPx() }
    Spacer(
        modifier = modifier
            .layout { measurable, constraints ->
                val band = exclusionBand(
                    constraints.maxWidth.toFloat(),
                    constraints.maxHeight.toFloat(),
                    box().center.y,
                    heightPx,
                )
                val placeable = measurable.measure(
                    Constraints.fixed(band.width.roundToInt(), band.height.roundToInt()),
                )
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, band.top.roundToInt()) }
            }
            .testTag(GESTURE_EXCLUSION_TAG)
            .excludeSystemGestures(),
    )
}

/** The full-width band [height] pixels tall centered on [centerY], kept inside a canvas [width] by [canvasHeight]. */
internal fun exclusionBand(width: Float, canvasHeight: Float, centerY: Float, height: Float): Rect {
    val band = minOf(height, canvasHeight)
    val top = (centerY - band / 2).coerceIn(0f, canvasHeight - band)
    return Rect(0f, top, width, top + band)
}

/** A node for each planting on screen, while a foot is big enough to tell them apart. */
@Composable
private fun PlantingNodes(state: YardUiState, viewport: YardViewport, callbacks: PlantingMapCallbacks) {
    val closeUp = with(LocalDensity.current) { CloseUpZoom.toPx() }
    val onScreen by remember(state.beds, state.plantings, viewport) {
        derivedStateOf {
            if (viewport.zoom < closeUp) {
                emptyList()
            } else {
                visiblePlantings(state.beds, state.plantings, viewport)
            }
        }
    }
    for ((bed, planting) in onScreen) {
        key(planting.id) {
            val isSelected = planting.id == state.selected?.id
            PlantingNode(
                planting = planting,
                drawnArea = BedAreas.toView(planting.area, bed),
                today = state.today,
                isSelected = isSelected,
                onSelect = { callbacks.onSelect(planting.id) },
                onNudge = callbacks.onNudge,
                modifier = Modifier.placedAt { viewport.pixelsOf(bed, planting.area) },
                otherBeds = remember(isSelected, state.beds, state.plantings) {
                    if (isSelected) bedsWithRoom(state, bed, planting) else emptyList()
                },
                onMoveToBed = callbacks.onMoveToBed,
            )
        }
    }
}

private fun bedsWithRoom(state: YardUiState, from: Bed, planting: Planting): List<Bed> = state.beds.filter { to ->
    to.id != from.id && roomFor(planting.area, from, to, state.plantings[to.id].orEmpty().map { it.area }) != null
}

private fun visiblePlantings(
    beds: List<Bed>,
    plantings: Map<Long, List<Planting>>,
    viewport: YardViewport,
): List<Pair<Bed, Planting>> {
    val screen = Rect(0f, 0f, viewport.size.width.toFloat(), viewport.size.height.toFloat())
    return beds.flatMap { bed -> plantings[bed.id].orEmpty().map { bed to it } }
        .filter { (bed, planting) -> viewport.pixelsOf(bed, planting.area).overlaps(screen) }
}

/** Sizes and places a node over [box], in map pixels, reading it while laying out so panning only moves it. */
internal fun Modifier.placedAt(box: () -> Rect): Modifier = layout { measurable, _ ->
    val rect = box()
    val width = rect.width.roundToInt().coerceAtLeast(1)
    val height = rect.height.roundToInt().coerceAtLeast(1)
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(width, height) { placeable.place(rect.left.roundToInt(), rect.top.roundToInt()) }
}
