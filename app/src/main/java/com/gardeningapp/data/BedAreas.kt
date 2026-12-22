package com.gardeningapp.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A lifted planting held in a bed: its [area] there, and whether it [fits], which is false over a planting. */
data class LiftedArea(val area: BedArea, val fits: Boolean)

/** One side of an area, for [BedAreas.resize]. */
enum class AreaEdge { Left, Top, Right, Bottom }

/**
 * All planting-area math, in whole units ([BedArea.UNITS_PER_FOOT] to the foot) with no floating point. It is pure:
 * the UI converts pixels, magnet reach and touch targets to bed units at the current zoom. Edges always land on whole
 * units, and an edge within `reach` of a neighbor's edge or the bed's edge snaps flush to it. See
 * docs/in-progress/planting-areas/tech-spec.md.
 *
 * `bed` is the bed's own area, from [BedArea.bed]; `others` are the other active plantings in it.
 */
object BedAreas {
    /** The step [firstFit] looks on: 1 inch. */
    private const val FIT_STEP = BedArea.UNITS_PER_FOOT / 12

    /** Whether [a] and [b] share any ground. Shared edges don't count. */
    fun overlaps(a: BedArea, b: BedArea): Boolean =
        a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom

    /** Whether [area] lies wholly inside [bed]. */
    fun fits(area: BedArea, bed: BedArea): Boolean =
        area.left >= bed.left && area.top >= bed.top && area.right <= bed.right && area.bottom <= bed.bottom

    /**
     * The area a quick tap at [point] plants: 12 by 12 inches centered on the tap, shifted inside the bed, trimmed from
     * neighbors, then magnetized. Null when [point] is inside a planting or under 2 inches fits.
     */
    fun spotAt(point: BedPoint, bed: BedArea, others: List<BedArea>, reach: Int): BedArea? {
        if (others.any { it.contains(point) } || !bed.contains(point)) return null
        val half = BedArea.UNITS_PER_FOOT / 2
        val left = (point.x - half).coerceIn(bed.left, max(bed.left, bed.right - BedArea.UNITS_PER_FOOT))
        val top = (point.y - half).coerceIn(bed.top, max(bed.top, bed.bottom - BedArea.UNITS_PER_FOOT))
        val full = Edges(
            left,
            top,
            min(bed.right, left + BedArea.UNITS_PER_FOOT),
            min(bed.bottom, top + BedArea.UNITS_PER_FOOT),
        )
        val open = trimmed(full, others, point) ?: return null
        // A side snapping out can reach past a corner of another neighbor, so it is trimmed once more.
        return trimmed(magnetized(open, bed, others, reach), others, point)?.toAreaOrNull()
    }

    private fun magnetized(edges: Edges, bed: BedArea, others: List<BedArea>, reach: Int): Edges {
        val crossY = edges.top to edges.bottom
        val crossX = edges.left to edges.right
        return Edges(
            magnet(edges.left, edgeCandidates(bed.left, others, crossY, Axis.X, leading = true), reach),
            magnet(edges.top, edgeCandidates(bed.top, others, crossX, Axis.Y, leading = true), reach),
            magnet(edges.right, edgeCandidates(bed.right, others, crossY, Axis.X, leading = false), reach),
            magnet(edges.bottom, edgeCandidates(bed.bottom, others, crossX, Axis.Y, leading = false), reach),
        )
    }

    /** The first whole foot, in reading order, that is wholly inside [bed] and open. Null when the bed is full. */
    fun firstOpenSpot(bed: BedArea, others: List<BedArea>): BedArea? {
        val foot = BedArea.UNITS_PER_FOOT
        for (row in 0 until bed.height / foot) {
            for (column in 0 until bed.width / foot) {
                val spot = BedArea(bed.left + column * foot, bed.top + row * foot, foot, foot)
                if (others.none { overlaps(it, spot) }) return spot
            }
        }
        return null
    }

    /**
     * A lifted planting at a new position: [area]'s size with its top-left corner at [at], held inside [bed] and
     * pulled flush to an edge within [reach], unless that would put a planting that fit onto another one. It never
     * slides around [others], so it doesn't fit where it overlaps one. Null when [bed] is smaller than the planting.
     */
    fun lift(area: BedArea, at: BedPoint, bed: BedArea, others: List<BedArea>, reach: Int): LiftedArea? {
        if (area.width > bed.width || area.height > bed.height) return null
        val crossY = at.y to at.y + area.height
        val crossX = at.x to at.x + area.width
        val left = pulled(
            at.x,
            area.width,
            edgeCandidates(bed.left, others, crossY, Axis.X, leading = true),
            edgeCandidates(bed.right, others, crossY, Axis.X, leading = false),
            reach,
        ).coerceIn(bed.left, bed.right - area.width)
        val top = pulled(
            at.y,
            area.height,
            edgeCandidates(bed.top, others, crossX, Axis.Y, leading = true),
            edgeCandidates(bed.bottom, others, crossX, Axis.Y, leading = false),
            reach,
        ).coerceIn(bed.top, bed.bottom - area.height)
        val pulledArea = BedArea(left, top, area.width, area.height)
        val heldArea = BedArea(
            at.x.coerceIn(bed.left, bed.right - area.width),
            at.y.coerceIn(bed.top, bed.bottom - area.height),
            area.width,
            area.height,
        )
        fun isOpen(spot: BedArea) = others.none { overlaps(it, spot) }
        // Each side snaps on its own, so together they can reach a corner neighbor that neither one crossed.
        val lifted = if (!isOpen(pulledArea) && isOpen(heldArea)) heldArea else pulledArea
        return LiftedArea(lifted, fits = isOpen(lifted))
    }

    /** The first open place a [width] by [height] rectangle fits, in reading order on a 1-inch step. */
    fun firstFit(width: Int, height: Int, bed: BedArea, others: List<BedArea>): BedArea? {
        for (top in bed.top..bed.bottom - height step FIT_STEP) {
            for (left in bed.left..bed.right - width step FIT_STEP) {
                val spot = BedArea(left, top, width, height)
                if (others.none { overlaps(it, spot) }) return spot
            }
        }
        return null
    }

    /** Where a side [size] long starting at [start] lands when either end is within [reach] of an edge. */
    private fun pulled(start: Int, size: Int, leading: List<Int>, trailing: List<Int>, reach: Int): Int =
        magnet(start, leading + trailing.map { it - size }, reach)

    /**
     * [area] with [edge] moved to [to]. It stops at the 2-inch minimum, the bed edge and neighbors, and snaps flush
     * to an edge within [reach].
     */
    fun resize(area: BedArea, edge: AreaEdge, to: Int, bed: BedArea, others: List<BedArea>, reach: Int): BedArea {
        val axis = if (edge == AreaEdge.Left || edge == AreaEdge.Right) Axis.X else Axis.Y
        val cross = if (axis == Axis.X) area.top to area.bottom else area.left to area.right
        val walls = walls(area, axis, cross, bed, others)
        return when (edge) {
            AreaEdge.Left -> {
                val left = magnet(to, listOf(walls.first), reach).coerceIn(walls.first, area.right - BedArea.MIN_SIDE)
                area.copy(left = left, width = area.right - left)
            }

            AreaEdge.Top -> {
                val top = magnet(to, listOf(walls.first), reach).coerceIn(walls.first, area.bottom - BedArea.MIN_SIDE)
                area.copy(top = top, height = area.bottom - top)
            }

            AreaEdge.Right -> {
                val right = magnet(to, listOf(walls.second), reach).coerceIn(area.left + BedArea.MIN_SIDE, walls.second)
                area.copy(width = right - area.left)
            }

            AreaEdge.Bottom -> {
                val bottom = magnet(to, listOf(walls.second), reach).coerceIn(area.top + BedArea.MIN_SIDE, walls.second)
                area.copy(height = bottom - area.top)
            }
        }
    }

    /**
     * The index in [areas] of the planting a touch at [point] means: the one under it, else the nearest whose
     * touch target holds it. A target is its area grown to at least [target] units a side around its center.
     */
    fun hit(point: BedPoint, areas: List<BedArea>, target: Int): Int? {
        areas.indexOfFirst { it.contains(point) }.takeIf { it >= 0 }?.let { return it }
        return areas.withIndex()
            .filter { (_, area) -> area.grownTo(target).contains(point) }
            .minByOrNull { (_, area) -> abs(area.centerX2 - 2 * point.x) + abs(area.centerY2 - 2 * point.y) }
            ?.index
    }

    /**
     * The side of the selected [area] whose handle holds [point], or null. A handle sits at the middle of a side and
     * reaches [target] units around it, but never further in or along than a third of the area, so the middle of a
     * small planting still moves it. [area] and [point] are in the same space, normally the bed as drawn.
     */
    fun handleAt(point: BedPoint, area: BedArea, target: Int): AreaEdge? {
        val half = target / 2
        val acrossX = min(half, area.width / 3)
        val acrossY = min(half, area.height / 3)
        val midX = area.left + area.width / 2
        val midY = area.top + area.height / 2
        return AreaEdge.entries.filter { edge ->
            when (edge) {
                AreaEdge.Left -> point.x in (area.left - half)..(area.left + acrossX) && abs(point.y - midY) <= acrossY

                AreaEdge.Right ->
                    point.x in (area.right - acrossX)..(area.right + half) && abs(point.y - midY) <= acrossY

                AreaEdge.Top -> point.y in (area.top - half)..(area.top + acrossY) && abs(point.x - midX) <= acrossX

                AreaEdge.Bottom ->
                    point.y in (area.bottom - acrossY)..(area.bottom + half) && abs(point.x - midX) <= acrossX
            }
        }.minByOrNull { edge ->
            when (edge) {
                AreaEdge.Left -> abs(point.x - area.left) + abs(point.y - midY)
                AreaEdge.Right -> abs(point.x - area.right) + abs(point.y - midY)
                AreaEdge.Top -> abs(point.x - midX) + abs(point.y - area.top)
                AreaEdge.Bottom -> abs(point.x - midX) + abs(point.y - area.bottom)
            }
        }
    }

    /** Whether [point] is inside [area]. Its left and top sides count, its right and bottom don't. */
    fun holds(area: BedArea, point: BedPoint): Boolean = area.contains(point)

    /** The side of an area, in bed coordinates, that is drawn as [viewEdge] in a bed turned like [bed]. */
    fun toBedEdge(viewEdge: AreaEdge, bed: Bed): AreaEdge = when (bed.placement.quarterTurns) {
        0 -> viewEdge

        1 -> when (viewEdge) {
            AreaEdge.Left -> AreaEdge.Bottom
            AreaEdge.Top -> AreaEdge.Left
            AreaEdge.Right -> AreaEdge.Top
            AreaEdge.Bottom -> AreaEdge.Right
        }

        2 -> when (viewEdge) {
            AreaEdge.Left -> AreaEdge.Right
            AreaEdge.Top -> AreaEdge.Bottom
            AreaEdge.Right -> AreaEdge.Left
            AreaEdge.Bottom -> AreaEdge.Top
        }

        3 -> when (viewEdge) {
            AreaEdge.Left -> AreaEdge.Top
            AreaEdge.Top -> AreaEdge.Right
            AreaEdge.Right -> AreaEdge.Bottom
            AreaEdge.Bottom -> AreaEdge.Left
        }

        else -> error("quarterTurns must be 0 to 3, was ${bed.placement.quarterTurns}")
    }

    /** [area], in bed coordinates, as it is drawn in a bed turned [bed]'s quarter turns clockwise like the map. */
    fun toView(area: BedArea, bed: Bed): BedArea {
        val width = bed.columnCount * BedArea.UNITS_PER_FOOT
        val height = bed.rowCount * BedArea.UNITS_PER_FOOT
        return when (bed.placement.quarterTurns) {
            0 -> area
            1 -> BedArea(height - area.bottom, area.left, area.height, area.width)
            2 -> BedArea(width - area.right, height - area.bottom, area.width, area.height)
            3 -> BedArea(area.top, width - area.right, area.height, area.width)
            else -> error("quarterTurns must be 0 to 3, was ${bed.placement.quarterTurns}")
        }
    }

    /** The inverse of [toView]: [view], as drawn, back in bed coordinates. */
    fun toBed(view: BedArea, bed: Bed): BedArea {
        val width = bed.columnCount * BedArea.UNITS_PER_FOOT
        val height = bed.rowCount * BedArea.UNITS_PER_FOOT
        return when (bed.placement.quarterTurns) {
            0 -> view
            1 -> BedArea(view.top, height - view.right, view.height, view.width)
            2 -> BedArea(width - view.right, height - view.bottom, view.width, view.height)
            3 -> BedArea(width - view.bottom, view.left, view.height, view.width)
            else -> error("quarterTurns must be 0 to 3, was ${bed.placement.quarterTurns}")
        }
    }

    private enum class Axis { X, Y }

    /** Four edges that may not make an area yet; trimming works on these. */
    private data class Edges(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val size: Long get() = max(0, right - left).toLong() * max(0, bottom - top)

        fun toAreaOrNull(): BedArea? = if (right - left >= BedArea.MIN_SIDE && bottom - top >= BedArea.MIN_SIDE) {
            BedArea(left, top, right - left, bottom - top)
        } else {
            null
        }

        fun overlaps(other: BedArea): Boolean =
            left < other.right && other.left < right && top < other.bottom && other.top < bottom
    }

    /**
     * Trims [edges] off every neighbor, one at a time, each time cutting the side that keeps more area and still
     * holds [keep]. Null when no cut works.
     */
    private fun trimmed(edges: Edges, others: List<BedArea>, keep: BedPoint): Edges? {
        var current = edges
        repeat(others.size + 1) {
            val blocker = others.firstOrNull { current.overlaps(it) } ?: return current
            val cuts = listOf(
                current.copy(left = blocker.right),
                current.copy(right = blocker.left),
                current.copy(top = blocker.bottom),
                current.copy(bottom = blocker.top),
            ).filter { it.left <= keep.x && keep.x <= it.right && it.top <= keep.y && keep.y <= it.bottom }
            current = cuts.maxByOrNull { it.size } ?: return null
            if (current.size == 0L) return null
        }
        return null
    }

    /** The nearest wall behind and ahead of [area] along [axis]: the bed's edge or the closest neighbor's. */
    private fun walls(
        area: BedArea,
        axis: Axis,
        cross: Pair<Int, Int>,
        bed: BedArea,
        others: List<BedArea>,
    ): Pair<Int, Int> {
        val blockers = others.filter { crosses(it, cross, axis) }
        val low = blockers.map { it.end(axis) }.filter { it <= area.start(axis) }.maxOrNull() ?: bed.start(axis)
        val high = blockers.map { it.start(axis) }.filter { it >= area.end(axis) }.minOrNull() ?: bed.end(axis)
        return low to high
    }

    /** Candidate flush positions for an edge: the bed's edge, and the facing edges of neighbors across [cross]. */
    private fun edgeCandidates(
        bedEdge: Int,
        others: List<BedArea>,
        cross: Pair<Int, Int>,
        axis: Axis,
        leading: Boolean,
    ): List<Int> = listOf(bedEdge) + others.filter { crosses(it, cross, axis) }
        .map { if (leading) it.end(axis) else it.start(axis) }

    private fun crosses(other: BedArea, cross: Pair<Int, Int>, axis: Axis): Boolean = if (axis == Axis.X) {
        other.top < cross.second && cross.first < other.bottom
    } else {
        other.left < cross.second && cross.first < other.right
    }

    /** [value], or the nearest of [candidates] when one is within [reach] of it. */
    private fun magnet(value: Int, candidates: List<Int>, reach: Int): Int =
        candidates.filter { abs(it - value) <= reach }.minByOrNull { abs(it - value) } ?: value

    private fun BedArea.start(axis: Axis) = if (axis == Axis.X) left else top

    private fun BedArea.end(axis: Axis) = if (axis == Axis.X) right else bottom

    private fun BedArea.contains(point: BedPoint) =
        point.x >= left && point.x < right && point.y >= top && point.y < bottom

    private val BedArea.centerX2: Int get() = left + right
    private val BedArea.centerY2: Int get() = top + bottom

    private fun BedArea.grownTo(target: Int): BedArea {
        val growX = max(0, target - width) / 2
        val growY = max(0, target - height) / 2
        return BedArea(left - growX, top - growY, width + 2 * growX, height + 2 * growY)
    }
}
