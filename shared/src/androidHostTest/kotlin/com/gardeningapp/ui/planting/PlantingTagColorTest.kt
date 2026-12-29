package com.gardeningapp.ui.planting

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.gardeningapp.ui.theme.GardenColorScheme
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertContains
import kotlin.test.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-xhdpi")
class PlantingTagColorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a planted crop's dates are on neutral pills, not red ones`() {
        composeRule.setContent {
            GardenTheme {
                PlantingDetailsSheet(
                    planting = PlantingPreviewData.garlic,
                    bedName = "Bed 2",
                    reminders = emptyList(),
                    packet = null,
                    today = PlantingPreviewData.today,
                    onEditClick = {},
                    onClearClick = {},
                    onNotesClick = {},
                    onDismiss = {},
                )
            }
        }

        val colors = sheetColors()

        assertContains(colors, GardenColorScheme.surfaceContainer.toArgb())
        assertFalse(GardenColorScheme.primaryContainer.toArgb() in colors)
    }

    // A sheet captures blank through the test API, so draw its window instead.
    private fun sheetColors(): Set<Int> {
        composeRule.mainClock.advanceTimeBy(SHEET_OPEN_MILLIS)
        composeRule.waitForIdle()
        return composeRule.runOnUiThread {
            val view = requireNotNull(ShadowDialog.getLatestDialog().window).decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            pixels.toSet()
        }
    }

    private companion object {
        const val SHEET_OPEN_MILLIS = 3000L
    }
}
