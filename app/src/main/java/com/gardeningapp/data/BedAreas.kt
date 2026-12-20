package com.gardeningapp.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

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
    /** Whether [a] and [b] share any ground. Shared edges don't count. */
    fun overlaps(a: BedArea, b: BedArea): Boolean =
        a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom

    /** Whether [area] lies wholly inside [bed]. */
    fun fits(area: BedArea, bed: BedArea): Boolean =
        area.left >= bed.left && area.top >= bed.top && area.right <= bed.right && area.bottom <= bed.bottom

    /**
     * The area drawn by a finger that went down at [anchor] and is now at [finger]: clamped to the bed, its moving
     * edges magnetized, and stopped at a neighbor by trimming whichever side keeps more area. Null when it is under
     * the minimum, or when [anchor] is already inside a planting.
     */
    fun draw(anchor: BedPoint, finger: BedPoint, bed: BedArea, others: List<BedArea>, reach: Int): BedArea? {
        if (others.any { it.contains(anchor) } || !bed.contains(anchor)) return null
        val tip = BedPoint(finger.x.coerceIn(bed.left, bed.right), finger.y.coerceIn(bed.top, bed.bottom))
        val isRightward = tip.x >= anchor.x
        val isDownward = tip.y >= anchor.y
        var left = min(anchor.x, tip.x)
        var right = max(anchor.x, tip.x)
        var top = min(anchor.y, tip.y)
        var bottom = max(anchor.y, tip.y)
        val crossY = top to bottom
        val crossX = left to right
        if (isRightward) {
            right = magnet(right, edgeCandidates(bed.right, others, crossY, Axis.X, leading = false), reach)
        } else {
            left = magnet(left, edgeCandidates(bed.left, others, crossY, Axis.X, leading = true), reach)
        }
        if (isDownward) {
            bottom = magnet(bottom, edgeCandidates(bed.bottom, others, crossX, Axis.Y, leading = false), reach)
        } else {
            top = magnet(top, edgeCandidates(bed.top, others, crossX, Axis.Y, leading = true), reach)
        }
        return trimmed(Edges(left, top, right, bottom), others, anchor)?.toAreaOrNull()
    }

    /**
     * The area a quick tap at [point] plants: 12 by 12 inches centered on the tap, shifted inside the bed, its edges
     * magnetized, and trimmed from neighbors. Null when [point] is inside a planting or under 2 inches fits.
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
        val crossY = full.top to full.bottom
        val crossX = full.left to full.right
        val magnetized = Edges(
            magnet(full.left, edgeCandidates(bed.left, others, crossY, Axis.X, leading = true), reach),
            magnet(full.top, edgeCandidates(bed.top, others, crossX, Axis.Y, leading = true), reach),
            magnet(full.right, edgeCandidates(bed.right, others, crossY, Axis.X, leading = false), reach),
            magnet(full.bottom, edgeCandidates(bed.bottom, others, crossX, Axis.Y, leading = false), reach),
        )
        return trimmed(magnetized, others, point)?.toAreaOrNull()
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
     * [area] moved by ([dx], [dy]), keeping its size. It stays in the bed and slides along neighbors, each axis on
     * its own, and an edge within [reach] of a neighbor or the bed edge snaps flush.
     */
    fun move(area: BedArea, dx: Int, dy: Int, bed: BedArea, others: List<BedArea>, reach: Int): BedArea {
        val movedX = slide(area, dx, Axis.X, bed, others, reach)
        return slide(movedX, dy, Axis.Y, bed, others, reach)
    }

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

    /** A step of ([viewDx], [viewDy]) on the bed as drawn, as a step in bed coordinates. */
    fun toBedStep(viewDx: Int, viewDy: Int, bed: Bed): BedPoint = when (bed.placement.quarterTurns) {
        0 -> BedPoint(viewDx, viewDy)
        1 -> BedPoint(viewDy, -viewDx)
        2 -> BedPoint(-viewDx, -viewDy)
        3 -> BedPoint(-viewDy, viewDx)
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

    private fun slide(area: BedArea, delta: Int, axis: Axis, bed: BedArea, others: List<BedArea>, reach: Int): BedArea {
        if (delta == 0) return area
        val cross = if (axis == Axis.X) area.top to area.bottom else area.left to area.right
        val size = if (axis == Axis.X) area.width else area.height
        val start = if (axis == Axis.X) area.left else area.top
        val (low, high) = walls(area, axis, cross, bed, others)
        var target = (start + delta).coerceIn(low, max(low, high - size))
        // Flush to a wall within reach: the leading edge to a wall behind it, the trailing edge to a wall ahead.
        val flushStart = magnet(target, listOf(low), reach)
        val flushEnd = magnet(target + size, listOf(high), reach) - size
        target = listOf(flushStart, flushEnd).filter { it != target }.minByOrNull { abs(it - target) } ?: target
        return if (axis == Axis.X) area.copy(left = target) else area.copy(top = target)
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
