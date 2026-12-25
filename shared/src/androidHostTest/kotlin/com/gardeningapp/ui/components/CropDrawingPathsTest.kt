package com.gardeningapp.ui.components

import com.gardeningapp.ResourceTest
import kotlin.test.Test
import kotlin.test.assertTrue

private const val SLACK = 0.25f

/** Android only: the iPhone's test runner has no graphics to build a path with. */
class CropDrawingPathsTest : ResourceTest() {
    private val drawings = CropDrawings.get()

    @Test
    fun `every path parses and stays inside the crop grid`() {
        for (art in drawings.all) {
            for (layer in art.layers) {
                for (path in layer.pieces + layer.path) {
                    val bounds = path.getBounds()

                    assertTrue(bounds.width > 0f || bounds.height > 0f, "${art.name} has an empty layer")
                    // Bounds take in a curve's control points, which may sit a hair outside the line itself.
                    assertTrue(
                        bounds.left >= -SLACK && bounds.top >= -SLACK && bounds.right <= CropArt.GRID + SLACK &&
                            bounds.bottom <= CropArt.GRID + SLACK,
                        "${art.name} leaves the grid: $bounds",
                    )
                }
            }
        }
    }
}
