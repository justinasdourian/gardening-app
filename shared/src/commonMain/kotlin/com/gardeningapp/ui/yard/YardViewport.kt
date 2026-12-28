package com.gardeningapp.ui.yard

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.data.YardRect
import kotlin.math.roundToInt

private const val ANIMATION_MILLIS = 280

/** Zooming to one bed, from its name or a tap while zoomed out. */
private const val BED_ZOOM_MILLIS = 320

/**
 * The map's view state, like `LazyListState`: how far it is zoomed and where the yard sits on screen. It's
 * view state rather than app state, so it lives in the composition and survives rotation through [Saver].
 *
 * [zoom] is pixels per foot. [offset] is where the yard's origin lands in the map's own coordinates, so a
 * point [x] feet along the yard is drawn at `offset.x + x * zoom`.
 */
@Stable
class YardViewport(
    zoom: Float = 1f,
    offset: Offset = Offset.Zero,
    hasFitted: Boolean = false,
    size: IntSize = IntSize.Zero,
    isFramingAll: Boolean = false,
) {
    var zoom: Float by mutableFloatStateOf(zoom)
        private set
    var offset: Offset by mutableStateOf(offset)
        private set

    /** The map's size in pixels. Zero until the first layout. */
    var size: IntSize by mutableStateOf(size)
        private set

    /** True while a lifted planting is on the move, when nothing else may pan the map to follow the selection. */
    var isCarrying: Boolean by mutableStateOf(false)

    /** False until the map has framed the beds for the first time. */
    var hasFitted: Boolean by mutableStateOf(hasFitted)

    /**
     * True from framing every bed until she zooms or pans, or something else moves the map. Zoom alone can't tell:
     * a map panned at the fit-all zoom is no longer showing her beds.
     */
    var isFramingAll: Boolean = isFramingAll
        private set

    private var limits = 1f..1f

    private var fitInsets = Rect.Zero

    /** The closest that framing every bed, or one, goes on its own. Pinching goes past it. */
    private var fitCap = Float.MAX_VALUE

    /**
     * Records a new map size. A map still framing every bed frames them again in the new shape, and any other view
     * keeps the same yard point at the middle of the map, so rotating or larger text doesn't throw the view off.
     */
    fun resizeTo(newSize: IntSize) {
        val old = size
        size = newSize
        if (old == IntSize.Zero || old == newSize) return
        if (isFramingAll) {
            hasFitted = false
        } else {
            offset += Offset((newSize.width - old.width) / 2f, (newSize.height - old.height) / 2f)
        }
    }

    /** The smallest zoom allowed: the one that shows [MIN_VISIBLE_YARD_FEET] of yard, or every bed if that's wider. */
    val minZoom: Float get() = limits.start

    /**
     * Sets the zoom range for a yard whose beds fill [bounds]. The smallest zoom shows at least
     * [MIN_VISIBLE_YARD_FEET] of yard across the map's narrower side, or every bed plus [FIT_ALL_MARGIN_FEET]
     * when that needs more; the largest is [maxZoom]. [insets] is the room the controls take, which fitting
     * keeps clear, and fitting stops at [fitCap].
     */
    fun configure(bounds: YardRect, maxZoom: Float, insets: Rect, fitCap: Float = maxZoom) {
        fitInsets = insets
        this.fitCap = fitCap
        val fitAllZoom = rawFitZoom(bounds.inflate(FIT_ALL_MARGIN_FEET)).coerceAtMost(minOf(fitCap, maxZoom))
        val roomZoom = minOf(room().width, room().height) / MIN_VISIBLE_YARD_FEET
        limits = minOf(fitAllZoom, roomZoom).coerceAtMost(maxZoom)..maxZoom
        if (zoom !in limits) zoom = zoom.coerceIn(limits)
    }

    /**
     * Shows an empty yard: the origin at the middle of the map at a fixed [zoom], so the cell [centerCell]
     * reports is a sensible place for the first bed. The first bed's [configure] replaces these limits.
     */
    fun showEmptyYard(zoom: Float) {
        limits = zoom..zoom
        isFramingAll = false
        this.zoom = zoom
        offset = Offset(size.width / 2f, size.height / 2f)
    }

    fun toYard(point: Offset): Offset = (point - offset) / zoom

    /** The yard cell at the middle of the map, where a new bed should appear. */
    fun centerCell(): YardCell {
        val center = toYard(Offset(size.width / 2f, size.height / 2f))
        // Panning is unbounded, but a bed can't be saved past the yard's limit.
        return YardCell(
            center.x.roundToInt().coerceIn(-CENTER_LIMIT, CENTER_LIMIT),
            center.y.roundToInt().coerceIn(-CENTER_LIMIT, CENTER_LIMIT),
        )
    }

    /** Pans by [pan] and zooms by [zoomFactor] about [centroid], both in map pixels. */
    fun transformBy(centroid: Offset, pan: Offset, zoomFactor: Float) {
        val newZoom = (zoom * zoomFactor).coerceIn(limits)
        isFramingAll = false
        offset = centroid - (centroid - offset) * (newZoom / zoom) + pan
        zoom = newZoom
    }

    /** Frames every bed in [rect], plus [FIT_ALL_MARGIN_FEET], with no animation. */
    fun jumpToFitAll(rect: YardRect) {
        val (newZoom, newOffset) = fitFor(rect.inflate(FIT_ALL_MARGIN_FEET))
        zoom = newZoom
        offset = newOffset
        isFramingAll = true
    }

    /** Frames every bed in [rect], plus [FIT_ALL_MARGIN_FEET], as the fit button does. */
    suspend fun animateToFitAll(rect: YardRect) {
        animateToFit(rect, FIT_ALL_MARGIN_FEET)
        isFramingAll = true
    }

    /**
     * Frames [rect], a bed, as close as it fits with [insets] pixels kept around it. It may go past the zoom that
     * framing every bed stops at, but never past the pinch limit.
     */
    suspend fun animateToBed(rect: YardRect, insets: Rect) {
        val room = Rect(insets.left, insets.top, size.width - insets.right, size.height - insets.bottom)
        val newZoom = minOf(room.width / rect.width, room.height / rect.height).coerceIn(limits)
        val center = Offset((rect.left + rect.right) / 2f, (rect.top + rect.bottom) / 2f)
        animateTo(newZoom, room.center - center * newZoom, BED_ZOOM_MILLIS)
    }

    /** Frames [rect] plus [margin] feet. With no margin, one bed fills the map. */
    suspend fun animateToFit(rect: YardRect, margin: Int = 0) {
        val (newZoom, newOffset) = fitFor(rect.inflate(margin))
        animateTo(newZoom, newOffset)
    }

    /** True when framing [rect] would noticeably enlarge it, so false once it already fills the map. */
    fun canZoomIn(rect: YardRect): Boolean = fitFor(rect).first > zoom * ZOOM_IN_THRESHOLD

    /**
     * Pans, without zooming, until [rect] is inside the map, [margin] pixels from its edges and clear of the
     * [topInset] and [bottomInset] pixels something covers. A [rect] too tall for that room keeps its top in view.
     */
    suspend fun animateIntoView(rect: YardRect, bottomInset: Float, margin: Float, topInset: Float = 0f) =
        animateIntoView(rect.toFeet(), bottomInset, margin, topInset)

    /** Like the [YardRect] one, for a [rect] in feet that needn't be whole, such as a planting's. */
    suspend fun animateIntoView(rect: Rect, bottomInset: Float, margin: Float, topInset: Float = 0f) {
        val shift = shiftIntoView(rect, zoom, offset, bottomInset, margin, topInset)
        if (shift != Offset.Zero) animateTo(zoom, offset + shift)
    }

    /**
     * Like [animateIntoView], but zooms out when [rect] is too big for the room, past [minZoom] if it must, so all
     * of it shows.
     */
    suspend fun animateWholeIntoView(rect: YardRect, bottomInset: Float, margin: Float, topInset: Float = 0f) {
        val roomWidth = size.width - 2 * margin
        val roomHeight = size.height - topInset - bottomInset - 2 * margin
        val newZoom = minOf(zoom, roomWidth / rect.width, roomHeight / rect.height)
        if (newZoom <= 0f || newZoom >= zoom) return animateIntoView(rect, bottomInset, margin, topInset)
        limits = minOf(limits.start, newZoom)..limits.endInclusive
        val kept = Offset(size.width / 2f, size.height / 2f).let { it - (it - offset) * (newZoom / zoom) }
        animateTo(newZoom, kept + shiftIntoView(rect.toFeet(), newZoom, kept, bottomInset, margin, topInset))
    }

    /** Frames [rect] inside [insets], as close as framing every bed goes. */
    suspend fun animateToFitWithin(rect: YardRect, insets: Rect) {
        val room = Rect(insets.left, insets.top, size.width - insets.right, size.height - insets.bottom)
        val newZoom = minOf(room.width / rect.width, room.height / rect.height, fitCap).coerceIn(limits)
        animateTo(newZoom, room.center - rect.toFeet().center * newZoom)
    }

    /** Moves [rect], in feet, to the middle of the map above the [bottomInset] pixels something covers. */
    suspend fun animateToMiddle(rect: Rect, bottomInset: Float) {
        val middle = Offset(size.width / 2f, (size.height - bottomInset) / 2f)
        animateTo(zoom, middle - rect.center * zoom)
    }

    /** How far to pan a view at [zoom] and [offset] to bring [rect] into the room [animateIntoView] describes. */
    private fun shiftIntoView(
        rect: Rect,
        zoom: Float,
        offset: Offset,
        bottomInset: Float,
        margin: Float,
        topInset: Float,
    ): Offset {
        val left = offset.x + rect.left * zoom
        val right = offset.x + rect.right * zoom
        val top = offset.y + rect.top * zoom
        val bottom = offset.y + rect.bottom * zoom
        val shiftX = when {
            right > size.width - margin -> size.width - margin - right
            else -> 0f
        }.let { if (left + it < margin) margin - left else it }
        val shiftY = when {
            bottom > size.height - bottomInset - margin -> size.height - bottomInset - margin - bottom
            else -> 0f
        }.let { if (top + it < topInset + margin) topInset + margin - top else it }
        return Offset(shiftX, shiftY)
    }

    private fun YardRect.toFeet() = Rect(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())

    private suspend fun animateTo(targetZoom: Float, targetOffset: Offset, millis: Int = ANIMATION_MILLIS) {
        isFramingAll = false
        val startZoom = zoom
        val startOffset = offset
        animate(0f, 1f, animationSpec = tween(millis)) { progress, _ ->
            zoom = lerp(startZoom, targetZoom, progress)
            offset = androidx.compose.ui.geometry.lerp(startOffset, targetOffset, progress)
        }
    }

    private fun room() = Rect(
        fitInsets.left,
        fitInsets.top,
        size.width - fitInsets.right,
        size.height - fitInsets.bottom,
    )

    private fun rawFitZoom(rect: YardRect): Float = minOf(room().width / rect.width, room().height / rect.height)

    private fun fitFor(rect: YardRect): Pair<Float, Offset> {
        val room = room()
        val newZoom = rawFitZoom(rect).coerceAtMost(fitCap).coerceIn(limits)
        val center = Offset((rect.left + rect.right) / 2f, (rect.top + rect.bottom) / 2f)
        return newZoom to room.center - center * newZoom
    }

    companion object {
        /** Free yard around the beds when framing all of them. */
        const val FIT_ALL_MARGIN_FEET = 1

        /** Yard the map can always show across its narrower side, so a lone bed has room around it to pan in. */
        const val MIN_VISIBLE_YARD_FEET = 40

        /** Framing a bed counts as zooming in only when it grows the bed by more than this factor. */
        private const val ZOOM_IN_THRESHOLD = 1.05f

        private const val CENTER_LIMIT = YardGeometry.MAX_COORDINATE / 2

        val Saver: Saver<YardViewport, Any> = listSaver(
            save = {
                listOf(
                    it.zoom,
                    it.offset.x,
                    it.offset.y,
                    it.hasFitted,
                    it.size.width,
                    it.size.height,
                    it.isFramingAll,
                )
            },
            restore = {
                YardViewport(
                    zoom = it[0] as Float,
                    offset = Offset(it[1] as Float, it[2] as Float),
                    hasFitted = it[3] as Boolean,
                    size = IntSize(it[4] as Int, it[5] as Int),
                    isFramingAll = it[6] as Boolean,
                )
            },
        )
    }
}
