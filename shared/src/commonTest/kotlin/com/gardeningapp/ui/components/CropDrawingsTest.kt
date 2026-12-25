package com.gardeningapp.ui.components

import com.gardeningapp.ResourceTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CropDrawingsTest : ResourceTest() {
    private val drawings = CropDrawings.get()

    @Test
    fun `there are 439 drawings and each has its own name`() {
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
}
