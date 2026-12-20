package com.gardeningapp.ui.bed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.components.PlantingLook
import com.gardeningapp.ui.components.drawArrivingPlanting
import com.gardeningapp.ui.components.drawPlanting
import com.gardeningapp.ui.components.rememberPlantingPaint
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.yard.DrawnPlanting
import com.gardeningapp.ui.yard.drawAreaOutline
import com.gardeningapp.ui.yard.drawBedFrame
import java.time.LocalDate

private val FitSideInset = 24.dp
private val FitVerticalInset = 16.dp

/**
 * The bed drawn big: its frame, its ground and every planting's area, with the selected one outlined and handled and
 * the one being added shown as an outline. A tap reports `onTap` with the point in the bed, the magnet's reach and
 * the touch target, both in bed units at the current zoom. One finger drawing, moving or resizing reports where it
 * ended. Each planting is also a node for screen readers, with actions for the selected one.
 */
@Composable
internal fun BedCanvas(
    bed: Bed,
    plantings: List<Planting>,
    today: LocalDate,
    isLoaded: Boolean,
    selectedId: Long?,
    draftArea: BedArea?,
    viewport: BedViewport,
    callbacks: BedCallbacks,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    LaunchedEffect(bed, viewport.size) {
        with(density) {
            val side = FitSideInset.toPx()
            val vertical = FitVerticalInset.toPx()
            viewport.configure(bed, Rect(side, vertical, side, vertical))
        }
    }
    val colors = GardenTheme.colors
    val handleFill = MaterialTheme.colorScheme.surface
    val paint = rememberPlantingPaint()
    val motion = rememberPlantingMotion(plantings, isLoaded, today)
    val drawn = remember(plantings, today, bed) {
        plantings.map { it.id to DrawnPlanting(PlantingLook(it, today), BedAreas.toView(it.area, bed)) }
    }
    val currentCallbacks by rememberUpdatedState(callbacks)
    val touchTargetPx = with(density) { TouchTarget.toPx() }
    val dragContext by rememberUpdatedState(DragContext(bed, plantings, selectedId, touchTargetPx))
    val session = remember(viewport) {
        AreaDragSession(
            viewport = viewport,
            context = { dragContext },
            onDrawn = { currentCallbacks.onDrawn(it) },
            onChange = { id, area, isResize -> currentCallbacks.onChangeArea(id, area, isResize) },
        )
    }
    val openGround = stringResource(R.string.bed_open_ground)
    val addPlanting = stringResource(R.string.bed_add_planting)
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag(BED_CANVAS_TAG)
            .onSizeChanged(viewport::resizeTo)
            .semantics {
                contentDescription = openGround
                customActions = listOf(
                    CustomAccessibilityAction(addPlanting) {
                        currentCallbacks.onAddFirstOpen()
                        true
                    },
                )
            }
            .pointerInput(viewport, session) {
                detectBedGestures(
                    onTap = { pixel ->
                        viewport.bedPointAt(pixel, dragContext.bed)?.let { point ->
                            currentCallbacks.onTap(point, viewport.magnetReach(), viewport.unitsOf(touchTargetPx))
                        }
                    },
                    onDragStart = session::start,
                    onDrag = session::update,
                    onDragEnd = session::finish,
                    onDragCancel = session::cancel,
                    onTransform = viewport::transformBy,
                )
            }
            .drawBehind {
                val topLeft = viewport.offset
                val bedSize = Size(bed.footprint.width * viewport.zoom, bed.footprint.height * viewport.zoom)
                drawBedFrame(topLeft, bedSize, viewport.zoom, colors)
                drawRect(colors.soil, topLeft, bedSize)
                val perUnit = viewport.perUnit
                val drag = session.drag
                for ((id, planting) in drawn) {
                    val view = drag?.takeIf { it.plantingId == id }?.area?.let { BedAreas.toView(it, bed) }
                        ?: planting.view
                    val at = topLeft + Offset(view.left * perUnit, view.top * perUnit)
                    val size = Size(view.width * perUnit, view.height * perUnit)
                    val arriving = motion.changes.planted?.takeIf { it.id == id }
                    if (arriving != null && motion.plantProgress() < 1f) {
                        drawArrivingPlanting(planting.look, at, size, paint, motion.plantProgress(), motion.isReduced)
                    } else {
                        drawPlanting(planting.look, at, size, paint)
                    }
                    if (id == selectedId) {
                        drawAreaOutline(at, size, colors.selectedSquare)
                        drawSelectionHandles(Rect(at, size), handleFill, colors.selectedSquare)
                    }
                }
                val draft = (drag as? AreaDrag.Drawing)?.area ?: draftArea
                draft?.let {
                    val view = BedAreas.toView(it, bed)
                    val at = topLeft + Offset(view.left * perUnit, view.top * perUnit)
                    drawDraftOutline(at, Size(view.width * perUnit, view.height * perUnit), colors.selectedSquare)
                }
            },
    ) {
        for (planting in plantings) {
            PlantingNode(
                planting = planting,
                bed = bed,
                today = today,
                viewport = viewport,
                isSelected = planting.id == selectedId,
                onSelect = { callbacks.onSelect(planting.id) },
                onNudge = callbacks.onNudge,
            )
        }
        SizeReadout(area = { session.drag?.area }, bed = bed, viewport = viewport)
        DepartingCrop(motion, viewport, viewport.size, bed)
    }
}

/** The planting a drag is moving or resizing, or null for one that is drawing. */
private val AreaDrag.plantingId: Long?
    get() = when (this) {
        is AreaDrag.Moving -> plantingId
        is AreaDrag.Resizing -> plantingId
        is AreaDrag.Drawing -> null
    }

internal const val BED_CANVAS_TAG = "bedCanvas"
