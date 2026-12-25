package com.gardeningapp.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.math.pow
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

    private fun givenPaint() {
        compose.setContent { GardenTheme { paint = rememberPlantingPaint() } }
        compose.waitForIdle()
    }

    private fun zooms(from: Float, to: Float, steps: Int) = List(steps) { from * (to / from).pow(it / (steps - 1f)) }

    private fun look(sowing: Sowing, plantCount: Int, isPlanned: Boolean = false) = PlantingLook(
        id = 1,
        cropName = "Tomato",
        variety = null,
        art = CropDrawings.get(ApplicationProvider.getApplicationContext()).find("Tomato", null),
        letter = "T",
        isPlanned = isPlanned,
        sowing = sowing,
        plantCount = plantCount,
    )

    private fun draw(look: PlantingLook, topLeft: Offset, size: Size, foot: Float) {
        val density = Density(2.625f)
        val canvas = Canvas(ImageBitmap(1, 1))
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, canvas, Size(1f, 1f)) {
            drawPlanting(look, topLeft, size, paint, foot)
        }
    }
}
