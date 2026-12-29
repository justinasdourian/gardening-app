package com.gardeningapp.ui.yard

import kotlin.test.Test
import kotlin.test.assertEquals

class YardSummaryTest {
    @Test
    fun `the header's counts can only break after a dot`() {
        val summary = unbroken("5 beds · 21 planted · 2 planned", separator = " · ")

        assertEquals(listOf("5\u00A0beds\u00A0·", "21\u00A0planted\u00A0·", "2\u00A0planned"), summary.split(" "))
    }
}
