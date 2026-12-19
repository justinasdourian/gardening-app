package com.gardeningapp.ui.bed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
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
import com.gardeningapp.ui.planting.plantingDescription
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.yard.DrawnPlanting
import com.gardeningapp.ui.yard.drawAreaOutline
import com.gardeningapp.ui.yard.drawBedFrame
import java.time.LocalDate
import kotlin.math.roundToInt

private val FitSideInset = 24.dp
private val FitVerticalInset = 16.dp

/** How close to a planting a touch must be to count for it: a comfortable fingertip. */
private val TouchTarget = 48.dp

/** The magnet's reach: 3 inches, in bed units, at the zoom the close-up opens with. */
private const val MAGNET_REACH_UNITS = 24

/**
 * The bed drawn big: its frame, its ground and every planting's area, with the selected one outlined and the one
 * being added shown as an outline. A tap reports [onTap] with the point in the bed, the magnet's reach and the touch
 * target, both in bed units at the current zoom. Each planting is also a node for screen readers.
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
    onTap: (point: BedPoint, reach: Int, target: Int) -> Unit,
    onSelect: (plantingId: Long) -> Unit,
    onAddFirstOpen: () -> Unit,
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
    val paint = rememberPlantingPaint()
    val motion = rememberPlantingMotion(plantings, isLoaded, today)
    val drawn = remember(plantings, today, bed) {
        plantings.map { it.id to DrawnPlanting(PlantingLook(it, today), BedAreas.toView(it.area, bed)) }
    }
    val currentTap by rememberUpdatedState(onTap)
    val openGround = stringResource(R.string.bed_open_ground)
    val addPlanting = stringResource(R.string.bed_add_planting)
    val currentAdd by rememberUpdatedState(onAddFirstOpen)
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
                        currentAdd()
                        true
                    },
                )
            }
            .pointerInput(viewport, bed) {
                detectBedGestures(
                    onTap = { pixel ->
                        viewport.bedPointAt(pixel, bed)?.let { point ->
                            val reach = (MAGNET_REACH_UNITS * viewport.fitZoom / viewport.zoom).roundToInt()
                            val target = (TouchTarget.toPx() / viewport.perUnit).roundToInt()
                            currentTap(point, reach, target)
                        }
                    },
                    onTransform = viewport::transformBy,
                )
            }
            .drawBehind {
                val topLeft = viewport.offset
                val bedSize = Size(bed.footprint.width * viewport.zoom, bed.footprint.height * viewport.zoom)
                drawBedFrame(topLeft, bedSize, viewport.zoom, colors)
                drawRect(colors.soil, topLeft, bedSize)
                val perUnit = viewport.perUnit
                for ((id, planting) in drawn) {
                    val view = planting.view
                    val at = topLeft + Offset(view.left * perUnit, view.top * perUnit)
                    val size = Size(view.width * perUnit, view.height * perUnit)
                    val arriving = motion.changes.planted?.takeIf { it.id == id }
                    if (arriving != null && motion.plantProgress() < 1f) {
                        drawArrivingPlanting(planting.look, at, size, paint, motion.plantProgress(), motion.isReduced)
                    } else {
                        drawPlanting(planting.look, at, size, paint)
                    }
                    if (id == selectedId) drawAreaOutline(at, size, colors.selectedSquare)
                }
                draftArea?.let {
                    val view = BedAreas.toView(it, bed)
                    val at = topLeft + Offset(view.left * perUnit, view.top * perUnit)
                    drawAreaOutline(at, Size(view.width * perUnit, view.height * perUnit), colors.selectedSquare)
                }
            },
    ) {
        for (planting in plantings) {
            PlantingNode(planting, bed, today, viewport) { onSelect(planting.id) }
        }
        DepartingCrop(motion, viewport, viewport.size, bed)
    }
}

/** A planting's invisible node: read aloud with its size, and activated to select it. */
@Composable
private fun PlantingNode(planting: Planting, bed: Bed, today: LocalDate, viewport: BedViewport, onSelect: () -> Unit) {
    val description = plantingDescription(planting, today)
    val view = remember(planting, bed) { BedAreas.toView(planting.area, bed) }
    Box(
        modifier = Modifier
            .layout { measurable, _ ->
                val box = viewport.pixelsOf(view)
                val width = box.width.roundToInt().coerceAtLeast(1)
                val height = box.height.roundToInt().coerceAtLeast(1)
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) { placeable.place(box.left.roundToInt(), box.top.roundToInt()) }
            }
            .clearAndSetSemantics {
                contentDescription = description
                onClick {
                    onSelect()
                    true
                }
            },
    )
}

internal const val BED_CANVAS_TAG = "bedCanvas"
