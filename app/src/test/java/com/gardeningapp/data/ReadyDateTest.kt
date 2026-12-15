package com.gardeningapp.data

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class ReadyDateTest {
    private val planted = LocalDate.of(2026, 5, 20)

    @Test
    fun `one number of days gives one date`() {
        val ready = checkNotNull(ReadyDate.estimate(planted, DayRange(80)))

        assertEquals(LocalDate.of(2026, 8, 8), ready.first)
        assertFalse(ready.isRange)
    }

    @Test
    fun `a range of days gives a range of dates`() {
        val ready = checkNotNull(ReadyDate.estimate(planted, DayRange(80, 110)))

        assertEquals(LocalDate.of(2026, 8, 8), ready.first)
        assertEquals(LocalDate.of(2026, 9, 7), ready.last)
        assertTrue(ready.isRange)
    }

    @Test
    fun `no days to maturity gives no estimate`() {
        assertNull(ReadyDate.estimate(planted, daysToMaturity = null))
    }
}
