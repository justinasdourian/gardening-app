package com.gardeningapp.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.ui.theme.CropPalette
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Pixels per unit of the crop grid. */
private const val SCALE = 10
private const val ROUNDING = 3
private const val CHANNEL = 0xFF

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DrawCropTest {
    private val soil = Color(0xFF8A6A50)
    private val green = Color(0xFF00FF00)

    @Test
    fun `every drawing draws planted and planned at every size`() {
        for (art in CropDrawings.get(ApplicationProvider.getApplicationContext()).all) {
            for (size in listOf(1, 24, 44, 200)) {
                for (isPlanned in listOf(false, true)) {
                    draw(art, size, isPlanned)
                }
            }
        }
    }

    @Test
    fun `a planned shape hides the line behind it`() {
        val line = CropLayer("M4 24L44 24", null, CropPalette.Line, 4f, CropLayerRole.Body)
        val square = CropLayer("M14 14L34 14L34 34L14 34z", green, CropPalette.Line, 1f, CropLayerRole.Body)

        val pixels = draw(art(line, square), size = 48 * SCALE, isPlanned = true)

        assertTrue(pixels.hasInk(x = 4..13, y = 24), "The line shows beside the shape")
        assertTrue(!pixels.hasInk(x = 16..32, y = 24), "The shape hides the line")
    }

    @Test
    fun `a planned open curve doesn't hide the shape under it`() {
        val square = CropLayer("M14 14L34 14L34 34L14 34z", green, CropPalette.Line, 1f, CropLayerRole.Body)
        // Closed up, this would cover the square's left edge.
        val curve = CropLayer("M4 4L24 24L4 44", null, CropPalette.Line, 1f, CropLayerRole.Body)

        val pixels = draw(art(square, curve), size = 48 * SCALE, isPlanned = true)

        assertTrue((18 * SCALE..30 * SCALE).any { pixels[14 * SCALE, it].toArgb() == CropPalette.Line.toArgb() })
    }

    @Test
    fun `a patch of color has no outline, and a planned crop leaves it out`() {
        val patch = CropLayer("M14 14L34 14L34 34L14 34z", green, CropPalette.Line, 0.01f, CropLayerRole.Body)

        val planted = draw(art(patch), size = 48 * SCALE, isPlanned = false)
        val planned = draw(art(patch), size = 48 * SCALE, isPlanned = true)

        assertEquals(green.toArgb(), planted[24 * SCALE, 24 * SCALE].toArgb())
        assertTrue(!planted.hasInk(x = 12..36, y = 14))
        assertEquals(0, planned[24 * SCALE, 24 * SCALE].toArgb())
        assertEquals(0, planned[24 * SCALE, 14 * SCALE].toArgb())
    }

    @Test
    fun `a cached icon looks the same as one drawn directly, the first time and after`() {
        val art = requireNotNull(CropDrawings.get(ApplicationProvider.getApplicationContext()).find("Lantana", null))

        for (isPlanned in listOf(false, true)) {
            val direct = draw(art, size = 96, isPlanned = isPlanned)

            repeat(2) {
                val cached = draw(art, size = 96, isPlanned = isPlanned, isCached = true)

                // Blending through a bitmap rounds a channel by a step or two.
                assertTrue(direct.farthestChannel(cached) <= ROUNDING, "planned=$isPlanned")
            }
        }
    }

    private fun PixelMap.farthestChannel(other: PixelMap): Int = (0 until width * height).maxOf {
        val mine = this[it % width, it / width].toArgb()
        val theirs = other[it % width, it / width].toArgb()
        (0 until Int.SIZE_BITS step Byte.SIZE_BITS).maxOf { shift ->
            abs((mine ushr shift and CHANNEL) - (theirs ushr shift and CHANNEL))
        }
    }

    private fun art(vararg layers: CropLayer) =
        CropArt("Test", "test", isPlain = true, matches = emptyList(), wash = Color.White, layers = layers.toList())

    private fun draw(art: CropArt, size: Int, isPlanned: Boolean, isCached: Boolean = false): PixelMap {
        val bitmap = ImageBitmap(size, size)
        val area = Size(size.toFloat(), size.toFloat())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), area) {
            val side = size.toFloat()
            if (isCached) {
                drawCachedCrop(art, Offset.Zero, side, isPlanned, showDetail = true, soil = soil)
            } else {
                drawCrop(art, Offset.Zero, side, isPlanned, showDetail = true, soil = soil)
            }
        }
        return bitmap.toPixelMap()
    }

    /** Whether any pixel along grid row [y], over grid columns [x], is Ink. */
    private fun PixelMap.hasInk(x: IntRange, y: Int): Boolean =
        (x.first * SCALE..x.last * SCALE).any { this[it, y * SCALE].toArgb() == CropPalette.Line.toArgb() }
}
