package com.gardeningapp.ui.components

import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SLACK = 0.25f

@RunWith(RobolectricTestRunner::class)
class CropDrawingsTest {
    private val drawings = CropDrawings.get(ApplicationProvider.getApplicationContext())

    @Test
    fun `there are 439 drawings, each with its own name`() {
        assertEquals(439, drawings.all.size)
        assertEquals(439, drawings.all.distinctBy { it.name.lowercase() }.size)
    }

    @Test
    fun `every family has a plain drawing`() {
        val missing = drawings.all.groupBy { it.family }.filterValues { family -> family.none { it.isPlain } }

        assertEquals(emptySet(), missing.keys)
    }

    @Test
    fun `every drawing is found by its own name`() {
        val lost = drawings.all.filter { drawings.find(it.name, null) !== it && it.isPlain }

        assertEquals(emptyList(), lost.map { it.name })
    }

    @Test
    fun `every variety name finds its own drawing`() {
        val plain = drawings.all.filter { it.isPlain }.groupBy { it.family }

        val lost = drawings.all.flatMap { art ->
            val crop = plain.getValue(art.family).first().name
            art.matches.filter { drawings.find(crop, it) !== art }.map { "${art.name}: $it" }
        }

        assertEquals(emptyList(), lost)
    }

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
