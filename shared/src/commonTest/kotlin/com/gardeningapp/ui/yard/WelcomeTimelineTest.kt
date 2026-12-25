package com.gardeningapp.ui.yard

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WelcomeTimelineTest {
    @Test
    fun `at the start nothing has shown`() {
        assertEquals(WelcomeFrame(markAlpha = 0f, writeFraction = 0f, riseFraction = 0f), WelcomeTimeline.at(0))
    }

    @Test
    fun `the mark is fully in by 300 ms and while the wordmark has barely begun`() {
        val frame = WelcomeTimeline.at(300)

        assertEquals(1f, frame.markAlpha)
        assertTrue(frame.writeFraction in 0f..0.2f)
        assertEquals(0f, frame.riseFraction)
    }

    @Test
    fun `the wordmark is fully written by 1600 ms and before the invitation rises`() {
        val frame = WelcomeTimeline.at(1_600)

        assertEquals(1f, frame.writeFraction)
        assertEquals(0f, frame.riseFraction)
    }

    @Test
    fun `everything has settled at 2250 ms and stays settled`() {
        val end = WelcomeFrame(markAlpha = 1f, writeFraction = 1f, riseFraction = 1f)

        assertEquals(end, WelcomeTimeline.at(2_250))
        assertEquals(end, WelcomeTimeline.at(60_000))
    }

    @Test
    fun `the wordmark writes on steadily rather than all at once`() {
        val halfway = WelcomeTimeline.at(900).writeFraction

        assertTrue(halfway > 0.2f && halfway < 0.9f)
    }
}
