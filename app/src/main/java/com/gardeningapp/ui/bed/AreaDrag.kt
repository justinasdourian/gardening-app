package com.gardeningapp.ui.bed

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.AreaEdge
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.Planting
import kotlin.math.roundToInt

/** How close to a planting a touch must be to count for it: a comfortable fingertip. */
internal val TouchTarget = 48.dp

/** The magnet's reach: 3 inches, in bed units, at the zoom the close-up opens with. */
private const val MAGNET_REACH_UNITS = 24

/** The magnet's reach in bed units at the current zoom: it keeps its distance on screen when zoomed in. */
internal fun BedViewport.magnetReach(): Int = (MAGNET_REACH_UNITS * fitZoom / zoom).roundToInt()

/** [pixels] in bed units at the current zoom. */
internal fun BedViewport.unitsOf(pixels: Float): Int = (pixels / perUnit).roundToInt()

/** A one-finger drag in progress, in bed coordinates: what it does, and the rectangle it has reached so far. */
internal sealed interface AreaDrag {
    /** Where the finger has taken it, or null while there is none to show. */
    val area: BedArea?

    /** Drawing a new planting from the open ground at [anchor]. */
    data class Drawing(val anchor: BedPoint, override val area: BedArea?) : AreaDrag

    /** Moving a planting that went down at [from], having started as [start]. */
    data class Moving(val plantingId: Long, val start: BedArea, val from: BedPoint, override val area: BedArea) :
        AreaDrag

    /** Dragging [edge] of a planting that started as [start], keeping [grab] units between finger and edge. */
    data class Resizing(
        val plantingId: Long,
        val start: BedArea,
        val edge: AreaEdge,
        val grab: Int,
        override val area: BedArea,
    ) : AreaDrag
}

/** What a drag needs to know about the close-up as it stands. */
internal class DragContext(val bed: Bed, val plantings: List<Planting>, val selectedId: Long?, val targetPx: Float)

/**
 * Turns one finger's moves into an [AreaDrag]: a handle of the selected planting resizes it, the planting itself
 * moves it, open ground draws a new one, and anything else (an unselected planting) does nothing. The live
 * rectangle is UI state and is shown in [drag]; [onDrawn] and [onChange] report where a finished drag ended.
 */
@Stable
internal class AreaDragSession(
    private val viewport: BedViewport,
    private val context: () -> DragContext,
    private val onDrawn: (BedArea) -> Unit,
    private val onChange: (plantingId: Long, area: BedArea, isResize: Boolean) -> Unit,
) {
    var drag: AreaDrag? by mutableStateOf(null)
        private set

    /** Starts the drag for a finger that went down at [pixel]. False when this touch drags nothing. */
    fun start(pixel: Offset): Boolean {
        val ctx = context()
        val bed = ctx.bed
        val target = viewport.unitsOf(ctx.targetPx)
        val point = viewport.bedPointNear(pixel, bed)
        val selected = ctx.plantings.firstOrNull { it.id == ctx.selectedId }
        if (selected != null) {
            val viewEdge = BedAreas.handleAt(
                viewport.viewPointAt(pixel),
                BedAreas.toView(selected.area, bed),
                target,
            )
            if (viewEdge != null) {
                val edge = BedAreas.toBedEdge(viewEdge, bed)
                val grab = selected.area.edgeAt(edge) - point.along(edge)
                drag = AreaDrag.Resizing(selected.id, selected.area, edge, grab, selected.area)
                return true
            }
            if (BedAreas.holds(selected.area, point)) {
                drag = AreaDrag.Moving(selected.id, selected.area, point, selected.area)
                return true
            }
        }
        val isOnPlanting = BedAreas.hit(point, ctx.plantings.map { it.area }, target) != null
        if (isOnPlanting || !BedAreas.holds(bed.area(), point)) return false
        drag = AreaDrag.Drawing(point, null)
        return true
    }

    /** Follows the finger to [pixel]. */
    fun update(pixel: Offset) {
        val current = drag ?: return
        val ctx = context()
        val bed = ctx.bed
        val point = viewport.bedPointNear(pixel, bed)
        val reach = viewport.magnetReach()
        drag = when (current) {
            is AreaDrag.Drawing ->
                current.copy(area = BedAreas.draw(current.anchor, point, bed.area(), ctx.areasExcept(null), reach))

            is AreaDrag.Moving -> current.copy(
                area = BedAreas.move(
                    current.start,
                    point.x - current.from.x,
                    point.y - current.from.y,
                    bed.area(),
                    ctx.areasExcept(current.plantingId),
                    reach,
                ),
            )

            is AreaDrag.Resizing -> current.copy(
                area = BedAreas.resize(
                    current.start,
                    current.edge,
                    point.along(current.edge) + current.grab,
                    bed.area(),
                    ctx.areasExcept(current.plantingId),
                    reach,
                ),
            )
        }
    }

    /** The finger lifted: reports where the drag ended, if it went anywhere. */
    fun finish() {
        val ended = drag ?: return
        drag = null
        val area = ended.area ?: return
        when (ended) {
            is AreaDrag.Drawing -> onDrawn(area)
            is AreaDrag.Moving -> if (area != ended.start) onChange(ended.plantingId, area, false)
            is AreaDrag.Resizing -> if (area != ended.start) onChange(ended.plantingId, area, true)
        }
    }

    /** A second finger came down or the touch was lost: the drag is dropped and nothing changes. */
    fun cancel() {
        drag = null
    }

    private fun Bed.area() = BedArea.bed(rowCount, columnCount)

    private fun DragContext.areasExcept(plantingId: Long?) = plantings.filter { it.id != plantingId }.map { it.area }

    private fun BedArea.edgeAt(edge: AreaEdge) = when (edge) {
        AreaEdge.Left -> left
        AreaEdge.Top -> top
        AreaEdge.Right -> right
        AreaEdge.Bottom -> bottom
    }

    private fun BedPoint.along(edge: AreaEdge) = if (edge == AreaEdge.Left || edge == AreaEdge.Right) x else y
}
