package com.gardeningapp.ui.components

import com.gardeningapp.ResourceTest
import com.gardeningapp.testFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CropMatchingTest : ResourceTest() {
    private val drawings = CropDrawings.get()

    private fun drawingFor(crop: String, variety: String? = null) = drawings.find(crop, variety)?.name

    @Test
    fun `every listed crop and variety gets its drawing or a letter`() {
        val table = testFile("crops/crop-matches.tsv")
        val cases = table.lineSequence()
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { it.split('\t') }
            .toList()

        val wrong = cases.mapNotNull { (crop, variety, expected) ->
            val found = drawingFor(crop, variety) ?: "-"
            "$crop / $variety: expected $expected, got $found".takeIf { found != expected }
        }

        assertEquals(214, cases.size)
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun `a planting with no variety shows the plain crop`() {
        assertEquals("Tomato", drawingFor("  toMATO "))
        assertEquals("Tomato", drawingFor("Tomato", ""))
        assertEquals("Pepper", drawingFor("Pepper"))
    }

    @Test
    fun `an empty name gets a letter seal`() {
        assertNull(drawingFor(""))
        assertNull(drawingFor(" ", "Sungold"))
    }

    @Test
    fun `the seal letter is the whole first character uppercased`() {
        assertEquals("H", sealLetter("  hosta"))
        assertEquals("🌶", sealLetter("🌶 hot ones"))
        assertEquals("", sealLetter(" "))
    }
}
