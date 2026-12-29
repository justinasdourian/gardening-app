package com.gardeningapp.data

import kotlin.test.Test
import kotlin.test.assertEquals

class NotesTextTest {
    private val tomato = "🍅"

    @Test
    fun `notes at the limit are kept and one over is cut`() {
        assertEquals(5_000, limitNotes("a".repeat(5_000)).length)
        assertEquals(5_000, limitNotes("a".repeat(5_001)).length)
    }

    @Test
    fun `an emoji counts as one character`() {
        assertEquals(1, notesLength(tomato))
        assertEquals(5_000, notesLength(limitNotes(tomato.repeat(5_001))))
    }

    @Test
    fun `a cut right after an emoji keeps the whole emoji`() {
        val text = "a".repeat(4_999) + tomato + "b"

        val cut = limitNotes(text)

        assertEquals("a".repeat(4_999) + tomato, cut)
    }
}
