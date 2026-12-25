package com.gardeningapp.ui.harvests

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.gardeningapp.data.CelebratedCrop
import com.gardeningapp.ui.components.CropArt
import com.gardeningapp.ui.components.CropDrawings
import com.gardeningapp.ui.components.drawBasketFront
import com.gardeningapp.ui.components.drawBasketHandle
import com.gardeningapp.ui.components.drawCrop
import com.gardeningapp.ui.components.drawSeal
import com.gardeningapp.ui.components.sealLetter
import com.gardeningapp.ui.theme.CropPalette
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/** How far the pale outline reaches past a crop, in crop grid units. */
private const val OUTLINE = 3f

/** Room around a drawing for its outline and for lines along the grid's edge. */
private const val BLEED = 7f
private const val OUTLINE_STEPS = 16

/** A drawing ready to move: [image] holds it centered, the drawing's own square being [side] pixels. */
class SpriteImage(val image: ImageBitmap, val side: Int)

/** Draws each crop and the basket into bitmaps once, so a frame only moves bitmaps. */
class SpritePainter(
    private val density: Density,
    private val layoutDirection: LayoutDirection,
    private val drawings: CropDrawings,
    private val textMeasurer: TextMeasurer,
    private val letterStyle: TextStyle,
) {
    /** The crop's drawing, or its letter seal, with a pale outline. */
    fun crop(crop: CelebratedCrop, side: Int): SpriteImage {
        val art = drawings.find(crop.cropName, crop.variety)
        val bleed = ceil(side * BLEED / CropArt.GRID).toInt()
        val plain = paint(side + 2 * bleed) {
            val corner = Offset(bleed.toFloat(), bleed.toFloat())
            if (art != null) {
                drawCrop(art, corner, side.toFloat(), isPlanned = false, showDetail = true, CropPalette.SealPaper)
            } else {
                val letter = sealLetter(crop.cropName)
                drawSeal(letter, corner, side.toFloat(), false, true, textMeasurer, letterStyle)
            }
        }
        return SpriteImage(outlined(plain, side * OUTLINE / CropArt.GRID), side)
    }

    fun handle(side: Int): SpriteImage = SpriteImage(paint(side) { drawBasketHandle(side.toFloat()) }, side)

    fun front(side: Int): SpriteImage = SpriteImage(paint(side) { drawBasketFront(side.toFloat()) }, side)

    private fun outlined(plain: ImageBitmap, radius: Float): ImageBitmap {
        val pale = ColorFilter.tint(CropPalette.SealPaper)
        return paint(plain.width) {
            repeat(OUTLINE_STEPS) {
                val angle = 2 * PI * it / OUTLINE_STEPS
                val shift = Offset((cos(angle) * radius).toFloat(), (sin(angle) * radius).toFloat())
                drawImage(plain, shift, colorFilter = pale)
            }
            drawImage(plain)
        }
    }

    private fun paint(side: Int, draw: DrawScope.() -> Unit): ImageBitmap {
        val image = ImageBitmap(side, side)
        val size = Size(side.toFloat(), side.toFloat())
        CanvasDrawScope().draw(density, layoutDirection, Canvas(image), size, draw)
        return image
    }
}
