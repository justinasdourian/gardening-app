package com.gardeningapp.ui.components

import androidx.test.core.app.ApplicationProvider
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CropMatchingTest {
    private val drawings = CropDrawings.get(ApplicationProvider.getApplicationContext())

    private fun drawingFor(crop: String, variety: String? = null) = drawings.find(crop, variety)?.name

    @Test
    fun `every listed crop and variety gets its drawing or a letter`() {
        val table = requireNotNull(javaClass.getResource("/crops/crop-matches.tsv")).readText()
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
    fun `the seal letter is the whole first character, uppercased`() {
        assertEquals("H", sealLetter("  hosta"))
        assertEquals("🌶", sealLetter("🌶 hot ones"))
        assertEquals("", sealLetter(" "))
    }
}
