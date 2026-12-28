package com.gardeningapp.ui.yard

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.YardRect
import kotlin.math.roundToInt

/** A planting that can be lifted: the selected one, or the new one ([plantingId] null). */
internal data class LiftTarget(val plantingId: Long?, val bed: Bed, val area: BedArea)

/**
 * A lifted planting: where it is drawn ([box], in yard feet) and where it would drop. [bed] is the bed under its
 * middle, or null over bare yard or a bed too small for it, and [area] is its place there, or the one it came from.
 * [isOverPlanting] tells why it can't drop in [bed].
 */
internal data class Lift(
    val target: LiftTarget,
    val box: Rect,
    val bed: Bed?,
    val area: BedArea,
    val fits: Boolean,
    val isOverPlanting: Boolean = false,
    /** Let go where it can't drop, and sliding home. */
    val isReturning: Boolean = false,
)

/**
 * Turns a press-and-hold or a drag of a planting into a [Lift]. The lifted rectangle is UI state in [lift]; the
 * repository hears where it ended only on a drop that fits ([onDrop]). A drop over another planting calls
 * [onBlocked], and any drop that doesn't take slides back. [beds] and [othersIn] read what the map shows, and
 * [magnetPx] and [slopPx] are in pixels.
 */
@Stable
internal class LiftSession(
    private val viewport: YardViewport,
    private val magnetPx: Float,
    private val slopPx: Float,
    private val beds: () -> List<Bed>,
    private val othersIn: (bedId: Long, exceptId: Long?) -> List<BedArea>,
    private val onDrop: (target: LiftTarget, bed: Bed, area: BedArea) -> Unit,
    private val onBlocked: () -> Unit,
) {
    var lift: Lift? by mutableStateOf(null)
        private set

    /** Where the finger is, in map pixels, so the map can scroll under it near its edges. */
    var finger: Offset by mutableStateOf(Offset.Zero)
        private set

    /** How far a returning planting has slid home, 0 to 1. */
    var slide: Float by mutableFloatStateOf(0f)

    /** From the finger to the planting's top-left corner, in yard feet. */
    private var grab = Offset.Zero
    private var down = Offset.Zero
    private var hasMoved by mutableStateOf(false)

    val isHeld: Boolean get() = lift?.isReturning == false

    /** Held, and moved far enough to mean it. */
    val isDragging: Boolean get() = isHeld && hasMoved

    fun start(pixel: Offset, target: LiftTarget) {
        val box = feetOf(target.bed, target.area)
        down = pixel
        println("DIAG lift start $pixel ${target.plantingId}")
        finger = pixel
        hasMoved = false
        slide = 0f
        grab = box.topLeft - viewport.toYard(pixel)
        lift = Lift(target, box, target.bed, target.area, fits = true)
        viewport.isCarrying = true
    }

    fun update(pixel: Offset) {
        if (!isHeld) return
        finger = pixel
        // A held finger wobbles, and the magnet would nudge the planting for it.
        if ((pixel - down).getDistance() > slopPx) hasMoved = true
        refresh()
    }

    /** Works the lift out again for the same finger, after the map scrolled under it. */
    fun refresh() {
        val current = lift?.takeIf { it.isReturning.not() && hasMoved } ?: return
        lift = liftAt(current.target, viewport.toYard(finger) + grab)
    }

    fun drop() {
        val ended = lift?.takeIf { !it.isReturning } ?: return
        val bed = ended.bed
        if (!ended.fits || bed == null) {
            if (ended.isOverPlanting) onBlocked()
            lift = ended.copy(isReturning = true)
            return
        }
        end()
        if (bed.id != ended.target.bed.id || ended.area != ended.target.area) onDrop(ended.target, bed, ended.area)
    }

    /** A second finger came down: the planting goes back as it was. */
    fun cancel() = end()

    /** A returning planting is home. */
    fun land() {
        if (lift?.isReturning == true) end()
    }

    /** Where the lifted planting is drawn now, in yard feet. */
    fun box(): Rect? {
        val current = lift ?: return null
        return if (current.isReturning) {
            lerp(current.box, feetOf(current.target.bed, current.target.area), slide)
        } else {
            current.box
        }
    }

    private fun end() {
        println("DIAG lift end")
        lift = null
        viewport.isCarrying = false
    }

    /** The planting with its top-left corner at [corner], in yard feet, in the bed under its middle. */
    private fun liftAt(target: LiftTarget, corner: Offset): Lift {
        val shape = BedAreas.toView(target.area, target.bed)
        val unit = BedArea.UNITS_PER_FOOT.toFloat()
        val free = Rect(corner, Size(shape.width / unit, shape.height / unit))
        val over = Lift(target, free, bed = null, area = target.area, fits = false)
        val bed = beds().firstOrNull { it.footprint.holds(free.center) } ?: return over
        val at = BedPoint(
            ((corner.x - bed.footprint.left) * unit).roundToInt(),
            ((corner.y - bed.footprint.top) * unit).roundToInt(),
        )
        val others = othersIn(bed.id, target.plantingId).map { BedAreas.toView(it, bed) }
        val lifted = BedAreas.lift(shape, at, viewBoundsOf(bed), others, viewport.unitsOf(magnetPx)) ?: return over
        val area = BedAreas.toBed(lifted.area, bed)
        return Lift(target, feetOf(bed, area), bed, area, lifted.fits, isOverPlanting = !lifted.fits)
    }

    private fun YardRect.holds(point: Offset) = point.x >= left && point.x < right && point.y >= top && point.y < bottom
}

/**
 * How far to pan the map this frame for a lifted planting held within [edge] pixels of the side of a [size] map:
 * [step] pixels toward that side, or nothing.
 */
internal fun edgeScroll(finger: Offset, size: IntSize, edge: Float, step: Float): Offset {
    fun along(at: Float, length: Int) = when {
        at < edge -> step
        at > length - edge -> -step
        else -> 0f
    }
    return Offset(along(finger.x, size.width), along(finger.y, size.height))
}
