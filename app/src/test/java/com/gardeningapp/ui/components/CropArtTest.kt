package com.gardeningapp.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CropArtTest {
    private fun drawingFor(name: String) = CropArt.forName(name)?.name

    @Test
    fun `a crop finds its drawing by name whatever the case and spacing`() {
        assertEquals("Tomato", drawingFor("Tomato"))
        assertEquals("Tomato", drawingFor("  toMATO "))
    }

    @Test
    fun `plural names find the singular drawing`() {
        assertEquals("Tomato", drawingFor("Tomatoes"))
        assertEquals("Pea", drawingFor("Peas"))
        assertEquals("Strawberry", drawingFor("Strawberries"))
        assertEquals("Radish", drawingFor("Radishes"))
    }

    @Test
    fun `a longer name is drawn as its last word`() {
        assertEquals("Tomato", drawingFor("Cherry tomato"))
        assertEquals("Pepper", drawingFor("Bell peppers"))
        assertEquals("Pea", drawingFor("Snap pea"))
        assertEquals("Corn", drawingFor("Sweet corn"))
        assertEquals("Kale", drawingFor("Lacinato   kale"))
    }

    @Test
    fun `courgette is drawn as zucchini`() {
        assertEquals("Zucchini", drawingFor("Courgettes"))
    }

    @Test
    fun `a crop without a drawing gets none`() {
        assertNull(drawingFor("Okra"))
        assertNull(drawingFor("Tomatillo"))
        assertNull(drawingFor(""))
    }

    @Test
    fun `the seal letter is the whole first character, uppercased`() {
        assertEquals("O", sealLetter("  okra"))
        assertEquals("🌶", sealLetter("🌶 hot ones"))
        assertEquals("", sealLetter(" "))
    }
}
