package com.gardeningapp.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.math.pow
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlantingArtTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var paint: PlantingPaint

    @Test
    fun `an icon as wide as its area's short side draws at any zoom`() {
        givenPaint()

        // Zoomed far out, a small planting's icon is exactly its short side, where rounding once crossed the limits.
        // It takes an unlucky place on the screen, so try many.
        for (foot in zooms(from = 24f, to = 96f, steps = 20)) {
            for (step in 0 until 100) {
                val topLeft = Offset(step * 10.3f, step * 17.7f)
                draw(look(Sowing.Planted, plantCount = 2), topLeft, Size(foot / 6, foot / 2), foot)
                draw(look(Sowing.Planted, plantCount = 2), topLeft, Size(foot / 2, foot / 6), foot)
            }
        }
    }

    @Test
    fun `plantings of every size, count and turn draw at any zoom`() {
        givenPaint()
        val looks = listOf(1, 2, 3, 12, 60, 500).map { look(Sowing.Planted, it) } +
            look(Sowing.Planted, plantCount = 4, isPlanned = true) +
            look(Sowing.Sown, plantCount = 1) +
            look(Sowing.Sown, plantCount = 1, isPlanned = true)
        // Sides in feet, each also turned a quarter.
        val sides = listOf(1 / 6f, 0.25f, 0.5f, 1f, 4f)

        for (foot in zooms(from = 4f, to = 1_500f, steps = 40)) {
            for (width in sides) {
                for (height in sides) {
                    for (look in looks) {
                        draw(look, Offset(foot * 0.7f, foot / 3), Size(foot * width, foot * height), foot)
                    }
                }
            }
        }
    }

    @Test
    fun `four corn plants in a strip are four icons alike at any zoom`() {
        givenPaint()

        for (foot in zooms(from = 70f, to = 105f, steps = 12)) {
            val pixels = render(look(Sowing.Planted, plantCount = 4, crop = "Corn"), Size(foot * 4, foot / 6), foot)

            // A strip too short for the label holds the same icon in each quarter.
            val inked = (0 until 4).map { quarter -> pixels.inked(fromX = quarter / 4f, toX = (quarter + 1) / 4f) }
            if (foot / 6 < LABEL_HEIGHT_PX) assertTrue(inked.min() > inked.max() / 2, "At $foot: $inked")
        }
    }

    @Test
    fun `a sown planting keeps an icon in a short body under its label`() {
        givenPaint()
        val look = look(Sowing.Sown, plantCount = 1, crop = "Carrot")

        // 40 tall: the label takes 24 and leaves 14 for the icon.
        val pixels = render(look, Size(120f, 40f), foot = 96f)

        assertTrue(pixels.inked(fromX = 0.4f, toX = 0.6f) > 0)
    }

    @Test
    fun `a planting that stacks its label keeps room for its icon`() {
        givenPaint()
        val look = look(Sowing.Sown, plantCount = 1, crop = "Carrot", variety = "Nantes Half Long")

        for (height in 24..90) {
            val pixels = render(look, Size(80f, height.toFloat()), foot = 96f)

            // Two lines and their padding take 40; the text is at the left, the icon in the middle.
            if (height >= 52) assertTrue(pixels.inked(fromX = 0.4f, toX = 0.6f, fromY = 40) > 0, "At $height")
        }
    }

    @Test
    fun `an unlabeled harvest basket leaves every plant showing`() {
        givenPaint()
        // A name too wide for the planting, so there is no label.
        val name = "Tomatillo verde grande"
        val harvested = look(Sowing.Planted, plantCount = 3, isHarvesting = true, name = name)
        val growing = look(Sowing.Planted, plantCount = 3, name = name)

        val beside = render(harvested, Size(90f, 40f), foot = 60f)
        val alone = render(growing, Size(90f - BASKET_ROOM, 40f), foot = 60f)

        val share = (88f - BASKET_ROOM) / 90f
        assertEquals(alone.inked(0f, (88f - BASKET_ROOM) / (90f - BASKET_ROOM)), beside.inked(0f, share))
    }

    @Test
    fun `nothing is drawn outside a planting of any shape at any zoom`() {
        givenPaint()
        val looks = listOf(1, 4, 12, 60).map { look(Sowing.Planted, it, crop = "Corn") } +
            look(Sowing.Planted, plantCount = 4, crop = "Corn", isHarvesting = true) +
            look(Sowing.Sown, plantCount = 1, crop = "Carrot")
        // Strips, a narrow row and small squares, in feet.
        val shapes = listOf(4f to 1 / 6f, 1 / 6f to 2f, 1f to 1 / 3f, 0.5f to 0.5f, 1f to 1f)

        for (foot in zooms(from = 24f, to = 300f, steps = 24)) {
            for ((width, height) in shapes) {
                for (look in looks) {
                    val pixels = render(look, Size(foot * width, foot * height), foot)

                    assertEquals(0, pixels.outside(), "${look.plantCount} of ${look.cropName} at $foot")
                }
            }
        }
    }

    /** A planting drawn with a clear margin around it. */
    private class Rendered(private val map: PixelMap, private val size: Size) {
        /** Pixels of the icons' dark lines between two shares of the planting's width. */
        fun inked(fromX: Float, toX: Float, fromY: Int = 0): Int {
            val xs = (MARGIN + (size.width * fromX).toInt()) until (MARGIN + (size.width * toX).toInt())
            val ys = (MARGIN + fromY) until MARGIN + size.height.toInt()
            return xs.sumOf { x -> ys.count { y -> map[x, y].alpha > 0.9f && map[x, y].luminance() < 0.4f } }
        }

        fun outside(): Int = (0 until map.width).sumOf { x ->
            (0 until map.height).count { y ->
                val isInside = x >= MARGIN - 1 && x <= MARGIN + size.width + 1 &&
                    y >= MARGIN - 1 && y <= MARGIN + size.height + 1
                !isInside && map[x, y].alpha > 0f
            }
        }
    }

    private fun render(look: PlantingLook, size: Size, foot: Float): Rendered {
        val bitmap = ImageBitmap(size.width.toInt() + 2 * MARGIN, size.height.toInt() + 2 * MARGIN)
        val canvasSize = Size(bitmap.width.toFloat(), bitmap.height.toFloat())
        CanvasDrawScope().draw(compose.density, LayoutDirection.Ltr, Canvas(bitmap), canvasSize) {
            drawPlanting(look, Offset(MARGIN.toFloat(), MARGIN.toFloat()), size, paint, foot)
        }
        return Rendered(bitmap.toPixelMap(), size)
    }

    private fun givenPaint() {
        compose.setContent { GardenTheme { paint = rememberPlantingPaint() } }
        compose.waitForIdle()
    }

    private fun zooms(from: Float, to: Float, steps: Int) = List(steps) { from * (to / from).pow(it / (steps - 1f)) }

    private fun look(
        sowing: Sowing,
        plantCount: Int,
        isPlanned: Boolean = false,
        crop: String = "Tomato",
        isHarvesting: Boolean = false,
        variety: String? = null,
        name: String = crop,
    ) = PlantingLook(
        id = 1,
        cropName = name,
        variety = variety,
        art = CropDrawings.get().find(crop, null),
        letter = crop.take(1),
        isPlanned = isPlanned,
        sowing = sowing,
        plantCount = plantCount,
        isHarvesting = isHarvesting,
    )

    private fun draw(look: PlantingLook, topLeft: Offset, size: Size, foot: Float) {
        val density = Density(2.625f)
        val canvas = Canvas(ImageBitmap(1, 1))
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, canvas, Size(1f, 1f)) {
            drawPlanting(look, topLeft, size, paint, foot)
        }
    }

    private companion object {
        const val MARGIN = 40

        /** A basket at 60 pixels to the foot, and its padding, at the test's density. */
        const val BASKET_ROOM = 20f

        /** The shortest strip that holds a line of label text at the test's density, 1. */
        const val LABEL_HEIGHT_PX = 18f
    }
}
