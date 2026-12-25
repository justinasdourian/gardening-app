package com.gardeningapp.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.planting.ClearSquareContent
import com.gardeningapp.ui.planting.PlantingPreviewData
import com.gardeningapp.ui.seeds.SeedsList
import com.gardeningapp.ui.seeds.seedList
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The fills of the plain tomato and the pink one, from the drawings file. */
private val Red = Color(0xFFD63A22)
private val Pink = Color(0xFFDB6A78)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CropVarietyScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the Clear sheet draws the planting's variety`() {
        composeRule.setContent {
            GardenTheme {
                ClearSquareContent(
                    planting = PlantingPreviewData.garlic.copy(cropName = "Tomato", variety = "Pink"),
                    removedDate = PlantingPreviewData.today,
                    latestDate = PlantingPreviewData.today,
                    notes = "",
                    today = PlantingPreviewData.today,
                    errorRes = null,
                    onRemovedDateChange = {},
                    onNotesChange = {},
                    onNotesLeave = {},
                    onConfirm = {},
                    onCancel = {},
                )
            }
        }

        assertTrue(isOnScreen(Pink))
        assertTrue(!isOnScreen(Red))
    }

    @Test
    fun `a crop heading in Seeds draws the plain crop, whatever its packets' varieties`() {
        val packet = SeedPacket(1, 1, "Tomato", "Pink", 2026, SeedAmount.Full, null, null, null)
        composeRule.setContent {
            GardenTheme { SeedsList(seedList(listOf(packet), query = ""), onOpenPacket = {}, onOpenCrop = {}) }
        }

        assertTrue(isOnScreen(Red))
        assertTrue(!isOnScreen(Pink))
    }

    private fun isOnScreen(color: Color): Boolean {
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        return (0 until pixels.height).any { y ->
            (0 until pixels.width).any { pixels[it, y].toArgb() == color.toArgb() }
        }
    }
}
