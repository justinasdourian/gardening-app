package com.gardeningapp.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CropDrawingsTest {
    @Test
    fun `every drawing parses and stays inside the crop grid`() {
        assertEquals(16, cropDrawings.size)
        for (art in cropDrawings) {
            for (layer in art.layers) {
                val bounds = layer.path.getBounds()

                assertTrue(bounds.width > 0f || bounds.height > 0f, "${art.name} has an empty layer")
                assertTrue(
                    bounds.left >= 0f && bounds.top >= 0f && bounds.right <= CropArt.GRID &&
                        bounds.bottom <= CropArt.GRID,
                    "${art.name} leaves the grid: $bounds",
                )
            }
        }
    }
}
