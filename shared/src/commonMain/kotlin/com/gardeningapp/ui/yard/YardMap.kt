package com.gardeningapp.ui.yard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.YardRect
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.yard_add_bed_action
import com.gardeningapp.ui.theme.GardenColors
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The closest framing beds goes on its own. Pinching goes on to one foot across the map's width. */
private val FitCapZoom = 72.dp
private val EmptyYardZoom = 36.dp

/** Room kept around one bed zoomed to: its sides and name, and a tray under it. */
private val ZoomSideInset = 32.dp
private val ZoomTopInset = 44.dp
private val ZoomBottomInset = 176.dp
private val FitSideInset = 24.dp
private val FitTopInset = 44.dp

/** Room kept clear at the bottom when framing beds, for the fit button. */
private val FitBottomInset = 72.dp

private const val SLIDE_BACK_MILLIS = 280

/** A map this many times as wide as it is tall is a sideways phone's. */
private const val WIDE_MAP_RATIO = 1.5f

/** The smallest rectangle holding every bed, or null for an empty yard. */
fun List<Bed>.bounds(): YardRect? = map { it.footprint }.reduceOrNull(YardRect::union)

/** How far outside the map a bed still gets drawn, to cover its name tag and outline. */
private val CullMargin = 48.dp

/**
 * The to-scale yard: a dot grid with every bed drawn on it, zoomable until one foot fills the map's width. A tap on a
 * planting selects it, one on a bed's open ground starts a new planting, and a tap on a bed's name zooms to it.
 * Holding a name opens the bed for editing, and holding bare yard starts a new bed's outline. While a bed or the
 * outline is being placed, dragging inside it moves it; a handle of the selected or new planting resizes it; any other
 * drag pans. Zoom is a pinch, or a double tap on bare yard and drag.
 */
@Composable
fun YardMap(
    state: YardUiState,
    viewport: YardViewport,
    editCallbacks: BedEditCallbacks,
    plantingCallbacks: PlantingMapCallbacks,
    modifier: Modifier = Modifier,
    /** How much of the map's bottom the reminder bar covers, which framing every bed keeps clear. */
    bottomCover: Dp = 0.dp,
) {
    val beds = state.beds
    val mode = state.mode
    FrameBeds(beds.bounds(), viewport, bottomCover)
    val zoomToBed = rememberZoomToBed(viewport)
    val areaDrag = rememberAreaDrag(state, viewport, plantingCallbacks)
    val motion = rememberPlantingMotion(
        remember(state.plantings) { state.plantings.values.flatten() },
        state.isLoaded,
    )
    val liftSession = rememberLiftSession(state, viewport, plantingCallbacks, motion.isReduced)
    val handlers = rememberGestureHandlers(
        state,
        viewport,
        editCallbacks,
        plantingCallbacks,
        areaDrag,
        liftSession,
        zoomToBed,
    )
    val slideBack = rememberSlideBack(mode)
    val colors = GardenTheme.colors
    val isEditing = mode is YardMode.Editing
    val addBedLabel = stringResource(Res.string.yard_add_bed_action)
    val currentEdit by rememberUpdatedState(editCallbacks)
    val closeUp = with(LocalDensity.current) { CloseUpZoom.toPx() }
    val isCloseUp by remember(viewport, closeUp) { derivedStateOf { viewport.zoom >= closeUp } }
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag(YARD_MAP_TAG)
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
            .pointerInput(viewport, handlers) { detectYardGestures(handlers) },
    ) {
        BedLayer(state, slideBack, viewport, areaDrag, liftSession, motion, isCloseUp, zoomToBed)
        (mode as? YardMode.Adding)?.let { AddingOutline(it, beds, viewport) }
        BedNodes(
            state = state,
            viewport = viewport,
            isCloseUp = isCloseUp,
            onZoomBed = zoomToBed,
            onEditBed = editCallbacks.onEditBed,
            onAddFirstOpen = plantingCallbacks.onAddFirstOpen,
        )
        PlantingLayer(state, viewport, areaDrag, liftSession, motion, plantingCallbacks)
    }
}

internal const val YARD_MAP_TAG = "yardMap"

/** Zooms to a bed, leaving room around it for its name and a tray. */
@Composable
private fun rememberZoomToBed(viewport: YardViewport): (Bed) -> Unit {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    return remember(viewport, density, scope) {
        val insets = with(density) {
            Rect(ZoomSideInset.toPx(), ZoomTopInset.toPx(), ZoomSideInset.toPx(), ZoomBottomInset.toPx())
        }
        val zoom: (Bed) -> Unit = { bed -> scope.launch { viewport.animateToBed(bed.footprint, insets) } }
        zoom
    }
}

/** Keeps the zoom limits current, and frames the beds the first time there are any. */
@Composable
private fun FrameBeds(bounds: YardRect?, viewport: YardViewport, bottomCover: Dp) {
    val density = LocalDensity.current
    var framedCover by remember { mutableStateOf<Dp?>(null) }
    LaunchedEffect(bounds, viewport.size, bottomCover) {
        if (viewport.size == IntSize.Zero) return@LaunchedEffect
        if (bounds == null) {
            // An empty yard starts over: the first bed added gets framed. Until then the zoom is a readable
            // one, because the dot grid and the first bed's spot both depend on pixels per foot.
            viewport.showEmptyYard(with(density) { EmptyYardZoom.toPx() })
            viewport.hasFitted = false
            return@LaunchedEffect
        }
        // The bar is measured after the first frame, so a map still showing every bed shows them again above it.
        val isNewCover = framedCover != null && framedCover != bottomCover
        framedCover = bottomCover
        with(density) {
            // Sideways the fit button sits beside the beds rather than under them.
            val isWide = viewport.size.width > viewport.size.height * WIDE_MAP_RATIO
            val bottom = maxOf(if (isWide) FitSideInset else FitBottomInset, bottomCover + Spacing.Small)
            val insets = Rect(FitSideInset.toPx(), FitTopInset.toPx(), FitSideInset.toPx(), bottom.toPx())
            val footAcross = viewport.size.width.toFloat()
            viewport.configure(bounds, maxZoom = footAcross, insets = insets, fitCap = FitCapZoom.toPx())
        }
        if (!viewport.hasFitted || (isNewCover && viewport.isFramingAll)) {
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

/**
 * Places one [YardBed] per bed. Zoom changes remeasure the beds; panning only moves them in the placement
 * step, so dragging the map never recomposes or remeasures anything.
 */
@Composable
private fun BedLayer(
    state: YardUiState,
    slideBack: SlideBack?,
    viewport: YardViewport,
    areaDrag: AreaDragSession,
    liftSession: LiftSession,
    motion: PlantingMotion,
    isCloseUp: Boolean,
    onZoomBed: (Bed) -> Unit,
) {
    val beds = state.beds
    val editing = state.mode as? YardMode.Editing
    val highlightedBedId = state.highlightedBed?.id
    val tagWidthsOf = rememberTagWidths()
    // Read while drawing, so a zoom redraws the tags without recomposing the beds.
    val tagWidths by remember(beds, editing?.bedId, tagWidthsOf) {
        derivedStateOf { tagWidthsOf(beds, viewport.zoom, editing?.bedId) }
    }
    val colors = GardenTheme.colors
    val namesOnTop = rememberNamesOnTop(beds, editing, slideBack, viewport) { tagWidths.getValue(it) }
    Layout(
        content = {
            for (bed in beds) {
                val emphasis = when {
                    bed.id == highlightedBedId -> BedEmphasis.ClearCrops
                    editing?.bedId != bed.id -> BedEmphasis.None
                    editing.drag?.isValid == false -> BedEmphasis.Blocked
                    else -> BedEmphasis.Selected
                }
                YardBed(
                    bed = bed,
                    plantings = state.plantings[bed.id].orEmpty(),
                    emphasis = emphasis,
                    tagWidth = { tagWidths.getValue(bed.id) },
                    frameOf = {
                        val lifted = liftSession.lift?.target?.plantingId
                        BedFrame(viewport.visibleIn(bed), areaDrag.drag, motion, lifted)
                    },
                    onZoom = if (isCloseUp) null else ({ onZoomBed(bed) }),
                )
            }
        },
        modifier = Modifier.fillMaxSize()
            .drawWithContent {
                drawContent()
                namesOnTop()
            }
            .drawAroundBeds(beds, editing?.bedId, viewport, colors),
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
 * While a bed is edited it is lifted above the others, and so is its outline. This draws the names again, over it,
 * the edited bed's last, so no other name covers it.
 */
@Composable
private fun rememberNamesOnTop(
    beds: List<Bed>,
    editing: YardMode.Editing?,
    slideBack: SlideBack?,
    viewport: YardViewport,
    tagWidth: (bedId: Long) -> Float,
): DrawScope.() -> Unit {
    val textMeasurer = rememberTextMeasurer(cacheSize = beds.size)
    val style = bedNameStyle()
    val colors = GardenTheme.colors
    val background = colors.mapBackground.copy(alpha = TAG_BACKGROUND_ALPHA)
    return draw@{
        if (editing == null) return@draw
        val frame = framePadding(viewport.zoom, MinFramePadding.toPx())
        for (bed in namingOrder(beds, editing.bedId)) {
            val corner = viewport.offset + cornerOf(bed, editing, slideBack) * viewport.zoom
            translate(corner.x, corner.y - frame) {
                drawBedNameTag(bed.name, tagWidth(bed.id), textMeasurer, style, background, colors.calyx)
            }
        }
    }
}

/** The order names are drawn in while a bed is edited: each covers those before it. */
internal fun namingOrder(beds: List<Bed>, editedBedId: Long): List<Bed> = beds.sortedBy { it.id == editedBedId }

/** What of the map is on screen, in [bed]'s own pixels. */
private fun YardViewport.visibleIn(bed: Bed): Rect = Rect(Offset.Zero - cornerOf(bed), size.toSize())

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
