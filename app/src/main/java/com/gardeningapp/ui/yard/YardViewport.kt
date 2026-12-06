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

/**
 * The map's view state, like `LazyListState`: how far it is zoomed and where the yard sits on screen. It's
 * view state rather than app state, so it lives in the composition and survives rotation through [Saver].
 *
 * [zoom] is pixels per foot. [offset] is where the yard's origin lands in the map's own coordinates, so a
 * point [x] feet along the yard is drawn at `offset.x + x * zoom`.
 */
@Stable
class YardViewport(zoom: Float = 1f, offset: Offset = Offset.Zero, hasFitted: Boolean = false) {
    var zoom: Float by mutableFloatStateOf(zoom)
        private set
    var offset: Offset by mutableStateOf(offset)
        private set

    /** The map's size in pixels. Zero until the first layout. */
    var size: IntSize by mutableStateOf(IntSize.Zero)

    /** False until the map has framed the beds for the first time. */
    var hasFitted: Boolean by mutableStateOf(hasFitted)

    private var limits = 1f..1f
    private var fitInsets = Rect.Zero

    /** The smallest zoom allowed: the one that shows every bed. */
    val minZoom: Float get() = limits.start

    /**
     * Sets the zoom range for a yard whose beds fill [bounds]. The smallest zoom shows every bed plus
     * [FIT_ALL_MARGIN_FEET]; the largest is [maxZoom]. [insets] is the room the controls take, which
     * fitting keeps clear.
     */
    fun configure(bounds: YardRect, maxZoom: Float, insets: Rect) {
        fitInsets = insets
        limits = rawFitZoom(bounds.inflate(FIT_ALL_MARGIN_FEET)).coerceAtMost(maxZoom)..maxZoom
        if (zoom !in limits) zoom = zoom.coerceIn(limits)
    }

    /**
     * Shows an empty yard: the origin at the middle of the map at a fixed [zoom], so the cell [centerCell]
     * reports is a sensible place for the first bed. The first bed's [configure] replaces these limits.
     */
    fun showEmptyYard(zoom: Float) {
        limits = zoom..zoom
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
        offset = centroid - (centroid - offset) * (newZoom / zoom) + pan
        zoom = newZoom
    }

    /** Frames every bed in [rect], plus [FIT_ALL_MARGIN_FEET], with no animation. */
    fun jumpToFitAll(rect: YardRect) {
        val (newZoom, newOffset) = fitFor(rect.inflate(FIT_ALL_MARGIN_FEET))
        zoom = newZoom
        offset = newOffset
    }

    /** Frames [rect] plus [margin] feet. With no margin, one bed fills the map. */
    suspend fun animateToFit(rect: YardRect, margin: Int = 0) {
        val (newZoom, newOffset) = fitFor(rect.inflate(margin))
        animateTo(newZoom, newOffset)
    }

    /** True when framing [rect] would noticeably enlarge it, so false once it already fills the map. */
    fun canZoomIn(rect: YardRect): Boolean = fitFor(rect).first > zoom * ZOOM_IN_THRESHOLD

    suspend fun animateZoomBy(factor: Float) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val newZoom = (zoom * factor).coerceIn(limits)
        animateTo(newZoom, center - (center - offset) * (newZoom / zoom))
    }

    private suspend fun animateTo(targetZoom: Float, targetOffset: Offset) {
        val startZoom = zoom
        val startOffset = offset
        animate(0f, 1f, animationSpec = tween(ANIMATION_MILLIS)) { progress, _ ->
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
        val newZoom = rawFitZoom(rect).coerceIn(limits)
        val center = Offset((rect.left + rect.right) / 2f, (rect.top + rect.bottom) / 2f)
        return newZoom to room.center - center * newZoom
    }

    companion object {
        /** Free yard around the beds when framing all of them. */
        const val FIT_ALL_MARGIN_FEET = 1

        /** Framing a bed counts as zooming in only when it grows the bed by more than this factor. */
        private const val ZOOM_IN_THRESHOLD = 1.05f

        private const val CENTER_LIMIT = YardGeometry.MAX_COORDINATE / 2

        val Saver: Saver<YardViewport, Any> = listSaver(
            save = { listOf(it.zoom, it.offset.x, it.offset.y, it.hasFitted) },
            restore = { YardViewport(it[0] as Float, Offset(it[1] as Float, it[2] as Float), it[3] as Boolean) },
        )
    }
}
