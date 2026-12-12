package com.gardeningapp.ui.yard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.Planting
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardRect
import com.gardeningapp.ui.planting.Square
import com.gardeningapp.ui.theme.GardenColors
import com.gardeningapp.ui.theme.GardenTheme
import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val MaxZoom = 72.dp
private val EmptyYardZoom = 36.dp
private val FitSideInset = 24.dp
private val FitTopInset = 44.dp

/** Room kept clear at the bottom when framing beds, for the fit button. */
private val FitBottomInset = 72.dp

private const val SLIDE_BACK_MILLIS = 280

/** The smallest rectangle holding every bed, or null for an empty yard. */
fun List<Bed>.bounds(): YardRect? = map { it.footprint }.reduceOrNull(YardRect::union)

/** How far outside the map a bed still gets drawn, to cover its name tag and outline. */
private val CullMargin = 48.dp

/**
 * The to-scale yard: a dot grid with every bed drawn on it. In garden mode a tap on a square reports it (or
 * zooms to its bed when squares are too small to hit), holding a bed or tapping its name tag opens it for
 * editing, and holding open ground starts a new bed's outline. While a bed or the outline is being placed,
 * dragging inside it moves it and any other drag pans. Zoom is a pinch, or a double tap on open ground and drag.
 */
@Composable
fun YardMap(
    beds: List<Bed>,
    plantings: Map<Long, Map<BedSquare, Planting>>,
    today: LocalDate,
    selectedSquare: Square?,
    mode: YardMode,
    viewport: YardViewport,
    onSquareClick: (Square) -> Unit,
    editCallbacks: BedEditCallbacks,
    modifier: Modifier = Modifier,
) {
    FrameBeds(beds.bounds(), viewport)
    val handlers = rememberGestureHandlers(beds, mode, viewport, onSquareClick, editCallbacks)
    val slideBack = rememberSlideBack(mode)
    val motion = rememberSquareMotion(YardSnapshot(beds, plantings), today)
    val colors = GardenTheme.colors
    val isEditing = mode is YardMode.Editing
    val addBedLabel = stringResource(R.string.yard_add_bed_action)
    val currentEdit by rememberUpdatedState(editCallbacks)
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged(viewport::resizeTo)
            .drawBehind {
                drawRect(if (isEditing) colors.editMapBackground else colors.mapBackground)
                drawDotGrid(viewport.zoom, viewport.offset, if (isEditing) colors.editMapDot else colors.mapDot)
            }
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(addBedLabel) {
                        currentEdit.onStartAddingInOpenGround(viewport.centerCell())
                        true
                    },
                )
            }
            .pointerInput(viewport) { detectYardGestures(handlers) },
    ) {
        BedLayer(beds, plantings, today, selectedSquare, mode, slideBack, motion, viewport)
        (mode as? YardMode.Adding)?.let { AddingOutline(it, beds, viewport) }
        DepartingCrop(motion, viewport)
    }
}

/** Keeps the zoom limits current, and frames the beds the first time there are any. */
@Composable
private fun FrameBeds(bounds: YardRect?, viewport: YardViewport) {
    val density = LocalDensity.current
    LaunchedEffect(bounds, viewport.size) {
        if (viewport.size == IntSize.Zero) return@LaunchedEffect
        if (bounds == null) {
            // An empty yard starts over: the first bed added gets framed. Until then the zoom is a readable
            // one, because the dot grid and the first bed's spot both depend on pixels per foot.
            viewport.showEmptyYard(with(density) { EmptyYardZoom.toPx() })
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

/** A bed dropped on another one, easing from where it was let go back to where it was. */
private class SlideBack(val bedId: Long, val from: BedPlacement, val progress: Animatable<Float, *>)

/** Eases a bed back when a drag ended somewhere invalid. [SlideBack.progress] runs from 1 (let go) to 0 (home). */
@Composable
private fun rememberSlideBack(mode: YardMode): SlideBack? {
    val progress = remember { Animatable(0f) }
    var slide by remember { mutableStateOf<SlideBack?>(null) }
    var previous by remember { mutableStateOf<YardMode.Editing?>(null) }
    LaunchedEffect(mode) {
        val before = previous
        previous = mode as? YardMode.Editing
        val drag = before?.drag
        if (mode is YardMode.Editing && mode.drag == null && drag != null && !drag.isValid) {
            slide = SlideBack(before.bedId, drag.placement, progress)
            progress.snapTo(1f)
            progress.animateTo(0f, tween(SLIDE_BACK_MILLIS))
            slide = null
        }
    }
    return slide
}

@Composable
private fun rememberGestureHandlers(
    beds: List<Bed>,
    mode: YardMode,
    viewport: YardViewport,
    onSquareClick: (Square) -> Unit,
    editCallbacks: BedEditCallbacks,
): YardGestureHandlers {
    val currentBeds by rememberUpdatedState(beds)
    val currentMode by rememberUpdatedState(mode)
    val currentClick by rememberUpdatedState(onSquareClick)
    val currentEdit by rememberUpdatedState(editCallbacks)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val tagLineHeight = bedNameStyle().lineHeight
    val tagWidthsOf = rememberTagWidths()
    return remember(viewport, density, tagLineHeight, tagWidthsOf) {
        val iconZoom = with(density) { CropIconMinSquare.toPx() }
        val sizes =
            with(density) { TouchSizes(tagReach(tagLineHeight), MinFramePadding.toPx()) }
        fun touchAt(point: Offset): YardTouch? {
            val editedId = (currentMode as? YardMode.Editing)?.bedId
            val widths = tagWidthsOf(currentBeds, viewport.zoom, editedId)
            return findTouch(currentBeds, YardView(viewport.zoom, viewport.offset), point, sizes, widths, editedId)
        }
        var lastSnap: BedPlacement? = null
        // Where a drag of the new bed's outline began, which is where it was when the finger went down.
        var newBedOrigin: BedPlacement? = null
        var pendingNewBedOrigin: BedPlacement? = null

        fun view() = YardView(viewport.zoom, viewport.offset)

        fun isOverOutline(point: Offset): Boolean = (currentMode as? YardMode.Adding)?.let {
            isOverFootprint(it.footprint, view(), point, sizes.minFramePadding)
        } == true

        fun startAddingAt(point: Offset, adding: YardMode.Adding?): Long {
            val feet = view().toYard(point)
            val cell = YardCell(floor(feet.x).toInt(), floor(feet.y).toInt())
            val rows = adding?.rowCount ?: YardMode.Adding.DEFAULT_ROWS
            val columns = adding?.columnCount ?: YardMode.Adding.DEFAULT_COLUMNS
            pendingNewBedOrigin = YardMode.Adding.centeredOn(cell, rows, columns)
            currentEdit.onStartAdding(cell)
            return NEW_BED_ID
        }

        fun dragOrigin(bedId: Long): BedPlacement? = when {
            bedId != NEW_BED_ID -> currentBeds.firstOrNull { it.id == bedId }?.placement
            else -> newBedOrigin
        }

        YardGestureHandlers(
            onTap = { point ->
                val touch = touchAt(point)
                when {
                    currentMode is YardMode.Adding -> if (!isOverOutline(point)) currentEdit.onCancelAdding()

                    touch == null -> if (currentMode is YardMode.Editing) currentEdit.onFinishEditing()

                    touch is YardTouch.Tag || currentMode is YardMode.Editing -> currentEdit.onEditBed(touch.bed.id)

                    // A bed that can't get any bigger on screen, such as a tall one in landscape, opens its square.
                    viewport.zoom < iconZoom && viewport.canZoomIn(touch.bed.footprint) ->
                        scope.launch { viewport.animateToFit(touch.bed.footprint) }

                    else -> (touch as YardTouch.Square).let {
                        currentClick(Square(it.bed.id, it.square.row, it.square.column))
                    }
                }
            },
            onTransform = viewport::transformBy,
            isOpenGround = { point -> touchAt(point) == null && !isOverOutline(point) },
            bedToDragAt = { point ->
                val editing = currentMode as? YardMode.Editing
                val bed = currentBeds.firstOrNull { it.id == editing?.bedId }
                when {
                    isOverOutline(point) -> NEW_BED_ID
                    else -> bed?.takeIf { isOverBed(it, view(), point, sizes.minFramePadding) }?.id
                }
            },
            onLongPress = { point ->
                val touch = touchAt(point)
                val adding = currentMode as? YardMode.Adding
                when {
                    touch != null -> touch.bed.id.also(currentEdit.onEditBed)
                    currentMode is YardMode.Garden || adding != null -> startAddingAt(point, adding)
                    else -> null
                }
            },
            onBedDrag = { bedId, delta ->
                if (delta == Offset.Zero && bedId == NEW_BED_ID) {
                    newBedOrigin = pendingNewBedOrigin ?: (currentMode as? YardMode.Adding)?.placement
                    pendingNewBedOrigin = null
                }
                val origin = dragOrigin(bedId)
                if (origin != null) {
                    val snapped = origin.copy(
                        yardX = origin.yardX + (delta.x / viewport.zoom).roundToInt(),
                        yardY = origin.yardY + (delta.y / viewport.zoom).roundToInt(),
                    )
                    // Only a change of cell is worth telling the view model, which checks for overlaps.
                    if (snapped != lastSnap || delta == Offset.Zero) {
                        if (bedId ==
                            NEW_BED_ID
                        ) {
                            currentEdit.onMoveAdding(snapped)
                        } else {
                            currentEdit.onBedDrag(bedId, snapped)
                        }
                    }
                    lastSnap = snapped
                }
            },
            onBedDrop = { bedId ->
                lastSnap = null
                newBedOrigin = null
                if (bedId != NEW_BED_ID) currentEdit.onBedDrop()
            },
        )
    }
}

/** Stands for the outline of the bed being added in the gesture handlers, which otherwise deal in bed ids. */
private const val NEW_BED_ID = -1L

/** The outline of a bed being added, drawn like a bed's edit outline: green, or red where it overlaps a bed. */
@Composable
private fun AddingOutline(adding: YardMode.Adding, beds: List<Bed>, viewport: YardViewport) {
    val colors = GardenTheme.colors
    val isBlocked = beds.any { it.footprint.overlaps(adding.footprint) }
    val color = if (isBlocked) MaterialTheme.colorScheme.error else colors.selectedSquare
    val footprint = adding.footprint
    Spacer(
        modifier = Modifier.fillMaxSize().drawBehind {
            val zoom = viewport.zoom
            val topLeft = viewport.offset + Offset(footprint.left * zoom, footprint.top * zoom)
            val bedSize = Size(footprint.width * zoom, footprint.height * zoom)
            val frame = framePadding(zoom, MinFramePadding.toPx())
            drawBedFrame(topLeft, bedSize, zoom, colors, alpha = OUTLINE_FRAME_ALPHA)
            drawRect(colors.soil, topLeft, bedSize, alpha = OUTLINE_SOIL_ALPHA)
            inset(
                topLeft.x,
                topLeft.y,
                size.width - topLeft.x - bedSize.width,
                size.height - topLeft.y - bedSize.height,
            ) {
                drawBedOutline(color, frame)
            }
        },
    )
}

private const val OUTLINE_FRAME_ALPHA = 0.5f
private const val OUTLINE_SOIL_ALPHA = 0.45f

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
    mode: YardMode,
    slideBack: SlideBack?,
    motion: SquareMotion,
    viewport: YardViewport,
) {
    val editing = mode as? YardMode.Editing
    val highlightedBedId = (mode as? YardMode.Highlight)?.bedId
    val tagWidthsOf = rememberTagWidths()
    // Read while drawing, so a zoom redraws the tags without recomposing the beds.
    val tagWidths by remember(beds, editing?.bedId, tagWidthsOf) {
        derivedStateOf { tagWidthsOf(beds, viewport.zoom, editing?.bedId) }
    }
    val colors = GardenTheme.colors
    Layout(
        content = {
            for (bed in beds) {
                val selected = selectedSquare?.takeIf { it.bedId == bed.id }?.let { BedSquare(it.row, it.column) }
                val emphasis = when {
                    bed.id == highlightedBedId -> BedEmphasis.ClearCrops
                    editing?.bedId != bed.id -> BedEmphasis.None
                    editing.drag?.isValid == false -> BedEmphasis.Blocked
                    else -> BedEmphasis.Selected
                }
                val planted = motion.changes.planted?.takeIf { it.bed.id == bed.id }
                YardBed(bed, plantings[bed.id].orEmpty(), today, selected, emphasis, { tagWidths.getValue(bed.id) }) {
                    planted?.let { Arrival(it.square, motion.plantProgress(), motion.isReduced) }
                }
            }
        },
        modifier = Modifier.fillMaxSize().drawAroundBeds(beds, editing?.bedId, viewport, colors),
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
            val margin = CullMargin.roundToPx()
            placeables.forEachIndexed { index, placeable ->
                val corner = cornerOf(beds[index], editing, slideBack)
                val x = (offset.x + corner.x * zoom).roundToInt()
                val y = (offset.y + corner.y * zoom).roundToInt()
                // A bed left unplaced isn't drawn, so a big yard costs only what is on screen.
                val drawnAt = IntRect(IntOffset(x, y), IntSize(placeable.width, placeable.height))
                if (isInView(drawnAt, IntSize(constraints.maxWidth, constraints.maxHeight), margin)) {
                    placeable.place(x, y, zIndex = if (beds[index].id == editing?.bedId) 1f else 0f)
                }
            }
        }
    }
}

/**
 * Draws what beds share: every frame under all the squares, and the seams over them. The bed being edited is left
 * out, because it is lifted above the others and draws its own frame.
 */
private fun Modifier.drawAroundBeds(
    beds: List<Bed>,
    editedBedId: Long?,
    viewport: YardViewport,
    colors: GardenColors,
): Modifier = drawWithContent {
    val view = YardView(viewport.zoom, viewport.offset)
    val footprints = beds.filter { it.id != editedBedId }.map { it.footprint }
    for (footprint in footprints) {
        val topLeft = view.offset + Offset(footprint.left * view.zoom, footprint.top * view.zoom)
        val size = Size(footprint.width * view.zoom, footprint.height * view.zoom)
        drawBedFrame(topLeft, size, view.zoom, colors)
    }
    drawContent()
    drawBedSeams(footprints, view, colors.mapBackground)
}

/** Where [bed]'s top-left corner is drawn, in feet: its own, or under the finger, or sliding home. */
private fun cornerOf(bed: Bed, editing: YardMode.Editing?, slideBack: SlideBack?): Offset {
    val home = Offset(bed.footprint.left.toFloat(), bed.footprint.top.toFloat())
    val held = editing?.takeIf { it.bedId == bed.id }?.drag?.placement
    val sliding = slideBack?.takeIf { it.bedId == bed.id }
    return when {
        held != null -> Offset(held.yardX.toFloat(), held.yardY.toFloat())

        sliding != null -> {
            val from = Offset(sliding.from.yardX.toFloat(), sliding.from.yardY.toFloat())
            home + (from - home) * sliding.progress.value
        }

        else -> home
    }
}
