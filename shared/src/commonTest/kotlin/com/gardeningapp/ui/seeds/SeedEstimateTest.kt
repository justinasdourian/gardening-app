package com.gardeningapp.ui.seeds

import com.gardeningapp.data.SeedAmount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SeedEstimateTest {
    @Test
    fun `a full packet says its count`() {
        assertEquals(SeedEstimate.Total(30), seedEstimate(SeedAmount.Full, 30))
    }

    @Test
    fun `some is half and low is a fifth and rounded to the nearest 5 from 20`() {
        assertEquals(SeedEstimate.About(15), seedEstimate(SeedAmount.Some, 30))
        assertEquals(SeedEstimate.About(10), seedEstimate(SeedAmount.Low, 50))
        assertEquals(SeedEstimate.About(25), seedEstimate(SeedAmount.Some, 49))
    }

    @Test
    fun `small guesses round to a whole seed and never to zero`() {
        assertEquals(SeedEstimate.About(3), seedEstimate(SeedAmount.Some, 5))
        assertEquals(SeedEstimate.About(1), seedEstimate(SeedAmount.Low, 3))
        assertEquals(SeedEstimate.About(1), seedEstimate(SeedAmount.Low, 1))
    }

    @Test
    fun `big guesses round to the nearest 50 from 200`() {
        assertEquals(SeedEstimate.About(250), seedEstimate(SeedAmount.Some, 500))
        assertEquals(SeedEstimate.About(300), seedEstimate(SeedAmount.Some, 620))
        assertEquals(SeedEstimate.About(50), seedEstimate(SeedAmount.Low, 250))
    }

    @Test
    fun `no count or a used-up packet has no estimate`() {
        assertNull(seedEstimate(SeedAmount.Some, null))
        assertNull(seedEstimate(SeedAmount.Empty, 30))
    }
}
