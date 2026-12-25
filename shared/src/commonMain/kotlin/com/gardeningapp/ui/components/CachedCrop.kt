package com.gardeningapp.ui.components

import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Room for a garden's worth of drawings at one zoom, and the last few zooms of a pinch. */
private const val CACHE_BYTES = 16 * 1024 * 1024
private const val BYTES_PER_PIXEL = 4

/** The widest icon worth keeping. The map's are far smaller. */
private const val MAX_CACHED_SIDE = 512

/** Room around the drawing, in crop grid units, for a heavy line along the grid's edge. */
private const val BLEED = 4f

private data class CropImage(
    val art: CropArt,
    val side: Int,
    val isPlanned: Boolean,
    val showDetail: Boolean,
    val soil: Color,
)

private val images = object : LruCache<CropImage, ImageBitmap>(CACHE_BYTES) {
    override fun sizeOf(key: CropImage, value: ImageBitmap): Int = value.width * value.height * BYTES_PER_PIXEL
}

/**
 * [drawCrop] through a bitmap, to the nearest pixel. The map draws the same icon once per plant, and a drawing can
 * have dozens of shapes: too slow to draw each time.
 */
internal fun DrawScope.drawCachedCrop(
    art: CropArt,
    topLeft: Offset,
    size: Float,
    isPlanned: Boolean,
    showDetail: Boolean,
    soil: Color,
) {
    val side = size.roundToInt()
    if (side !in 1..MAX_CACHED_SIDE) {
        drawCrop(art, topLeft, size, isPlanned, showDetail, soil)
        return
    }
    val bleed = ceil(side * BLEED / CropArt.GRID).toInt()
    val key = CropImage(art, side, isPlanned, showDetail, soil)
    val image = images[key] ?: render(key, bleed).also { images.put(key, it) }
    val at = topLeft - Offset(bleed.toFloat(), bleed.toFloat())
    drawImage(image, Offset(at.x.roundToInt().toFloat(), at.y.roundToInt().toFloat()))
}

private fun DrawScope.render(key: CropImage, bleed: Int): ImageBitmap {
    val width = key.side + 2 * bleed
    val image = ImageBitmap(width, width)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(image), Size(width.toFloat(), width.toFloat())) {
        val corner = Offset(bleed.toFloat(), bleed.toFloat())
        drawCrop(key.art, corner, key.side.toFloat(), key.isPlanned, key.showDetail, key.soil)
    }
    return image
}
