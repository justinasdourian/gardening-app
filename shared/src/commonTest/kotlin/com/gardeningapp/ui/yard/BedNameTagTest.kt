package com.gardeningapp.ui.yard

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BedNameTagTest {
    /** Every character is 10 wide, so widths are easy to reason about. */
    private fun fit(name: String, maxWidth: Float) = fitName(name, maxWidth) { it.length * 10f }

    @Test
    fun `a name that fits is left alone`() {
        assertEquals("Herbs", fit("Herbs", maxWidth = 50f))
    }

    @Test
    fun `a long name keeps the most it can and ends in three dots`() {
        assertEquals("Garlic...", fit("Garlic bed number two", maxWidth = 90f))
    }

    @Test
    fun `trailing spaces are dropped before the dots`() {
        assertEquals("Garlic...", fit("Garlic bed", maxWidth = 95f))
    }

    @Test
    fun `when fewer than three letters fit nothing is drawn but the calyx`() {
        assertEquals("", fit("Strawberries", maxWidth = 20f))
        assertEquals("", fit("Strawberries", maxWidth = 40f))
    }

    private fun tag(name: String, room: Float) = tagText(name, room, calyxRoom = 20f) { it.length * 10f }

    @Test
    fun `the calyx leads a name that fits beside it`() {
        assertEquals(TagText("Herbs", hasCalyx = true), tag("Herbs", room = 70f))
    }

    @Test
    fun `the calyx gives up its room before the name is cut`() {
        assertEquals(TagText("Herbs", hasCalyx = false), tag("Herbs", room = 60f))
    }

    @Test
    fun `there is no tag when fewer than three letters would fit`() {
        assertNull(tag("Strawberries", room = 50f))
    }
}
