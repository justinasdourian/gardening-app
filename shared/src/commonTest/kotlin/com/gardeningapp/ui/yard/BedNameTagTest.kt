package com.gardeningapp.ui.yard

import kotlin.test.Test
import kotlin.test.assertEquals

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
    fun `when fewer than two letters fit nothing is drawn but the calyx`() {
        assertEquals("", fit("Strawberries", maxWidth = 20f))
        assertEquals("", fit("Strawberries", maxWidth = 40f))
    }
}
