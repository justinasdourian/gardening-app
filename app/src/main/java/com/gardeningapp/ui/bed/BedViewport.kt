package com.gardeningapp.ui.bed

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.unit.IntSize
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import kotlin.math.floor
import kotlin.math.max

/**
 * How the close-up shows its bed: [zoom] pixels per foot and where the bed's top-left corner sits ([offset]). It
 * opens fitted. Two fingers pinch from the fit up to one foot across the screen's width, and the bed always stays on
 * screen. State is read while drawing and placing, so panning never recomposes anything.
 */
@Stable
class BedViewport {
    var size by mutableStateOf(IntSize.Zero)
        private set
    var zoom by mutableFloatStateOf(0f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    /** Room the sheet or tray at the bottom takes, which the bed is kept clear of. */
    private var bottomInset = 0f
    private var hasFitted = false
    private var widthFeet = 0f
    private var heightFeet = 0f
    private var insets = Rect.Zero

    /** The zoom at which the whole bed fits. Pinching never goes below it. */
    var fitZoom = 0f
        private set
    private var maxZoom = 0f

    /** Pixels per bed unit ([BedArea.UNITS_PER_FOOT] to the foot). */
    val perUnit: Float get() = zoom / BedArea.UNITS_PER_FOOT

    fun resizeTo(newSize: IntSize) {
        size = newSize
    }

    /** Sets the zoom limits for [bed], and fits it the first time. Call again when the size or bed changes. */
    fun configure(bed: Bed, insets: Rect) {
        if (size == IntSize.Zero) return
        this.insets = insets
        widthFeet = bed.footprint.width.toFloat()
        heightFeet = bed.footprint.height.toFloat()
        val roomWidth = size.width - insets.left - insets.right
        val roomHeight = size.height - insets.top - insets.bottom
        fitZoom = minOf(roomWidth / widthFeet, roomHeight / heightFeet)
        maxZoom = max(fitZoom, size.width.toFloat())
        if (!hasFitted) {
            zoom = fitZoom
            offset = clamp(Offset.Zero, zoom)
            hasFitted = true
        } else {
            zoom = zoom.coerceIn(fitZoom, maxZoom)
            offset = clamp(offset, zoom)
        }
    }

    /** Zooms by [zoomChange] around [centroid] and pans by [pan], all in pixels. */
    fun transformBy(centroid: Offset, pan: Offset, zoomChange: Float) {
        val newZoom = (zoom * zoomChange).coerceIn(fitZoom, maxZoom)
        val ratio = newZoom / zoom
        zoom = newZoom
        offset = clamp(centroid - (centroid - offset) * ratio + pan, newZoom)
    }

    /**
     * Keeps [bottomInset] pixels at the bottom clear, and eases the view so [area] (in bed units, as drawn) shows
     * above it. With no [area] the bed just settles back into the room it has.
     */
    suspend fun reveal(area: BedArea?, bottomInset: Float) {
        val from = offset
        val to = revealTarget(area, bottomInset)
        if (from != to) animate(0f, 1f) { progress, _ -> offset = lerp(from, to, progress) }
    }

    /** Where [reveal] ends up: [offset] moved just enough to show [area] above [bottomInset], and kept on screen. */
    fun revealTarget(area: BedArea?, bottomInset: Float): Offset {
        this.bottomInset = bottomInset
        var target = offset
        if (area != null) {
            val box = pixelsOf(area)
            val top = insets.top
            val bottom = size.height - insets.bottom - bottomInset
            val dy = when {
                box.height > bottom - top || box.top < top -> top - box.top
                box.bottom > bottom -> bottom - box.bottom
                else -> 0f
            }
            val left = insets.left
            val right = size.width - insets.right
            val dx = when {
                box.width > right - left || box.left < left -> left - box.left
                box.right > right -> right - box.right
                else -> 0f
            }
            target = offset + Offset(dx, dy)
        }
        return clamp(target, zoom)
    }

    /** Where [area], in bed units as drawn (turned like the bed), sits on screen. */
    fun pixelsOf(area: BedArea): Rect = Rect(
        offset.x + area.left * perUnit,
        offset.y + area.top * perUnit,
        offset.x + area.right * perUnit,
        offset.y + area.bottom * perUnit,
    )

    /** The point of [bed] under [pixel] (in bed coordinates, before turning), or null off the bed. */
    fun bedPointAt(pixel: Offset, bed: Bed): BedPoint? {
        if (perUnit == 0f) return null
        val view = viewPointAt(pixel)
        val turned = BedAreas.toView(BedArea.bed(bed.rowCount, bed.columnCount), bed)
        if (view.x !in turned.left until turned.right || view.y !in turned.top until turned.bottom) return null
        return bedPointNear(pixel, bed)
    }

    /** The unit under [pixel] on the bed as drawn (turned like the map), even off the bed. */
    fun viewPointAt(pixel: Offset): BedPoint {
        val unit = (pixel - offset) / perUnit
        return BedPoint(floor(unit.x).toInt(), floor(unit.y).toInt())
    }

    /** Like [bedPointAt] but also for a pixel off the bed, where the point lies outside it. For dragging. */
    fun bedPointNear(pixel: Offset, bed: Bed): BedPoint {
        val view = viewPointAt(pixel)
        return BedAreas.toBed(BedArea(view.x, view.y, 1, 1), bed).let { BedPoint(it.left, it.top) }
    }

    private fun clamp(candidate: Offset, atZoom: Float): Offset {
        val width = widthFeet * atZoom
        val height = heightFeet * atZoom
        return Offset(
            clampAxis(candidate.x, width, insets.left, size.width - insets.right),
            clampAxis(candidate.y, height, insets.top, size.height - insets.bottom - bottomInset),
        )
    }

    private fun clampAxis(value: Float, content: Float, start: Float, end: Float): Float =
        if (content <= end - start) start + (end - start - content) / 2 else value.coerceIn(end - content, start)

    companion object {
        val Saver: Saver<BedViewport, List<Float>> = Saver(
            save = { listOf(it.zoom, it.offset.x, it.offset.y) },
            restore = { saved ->
                BedViewport().apply {
                    zoom = saved[0]
                    offset = Offset(saved[1], saved[2])
                    hasFitted = true
                }
            },
        )
    }
}
