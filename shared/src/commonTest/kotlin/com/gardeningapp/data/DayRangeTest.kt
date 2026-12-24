package com.gardeningapp.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class DayRangeTest {
    @Test
    fun `a single number and a range are read and written back`() {
        assertEquals(DayRange(60), DayRange.parse("60"))
        assertEquals(DayRange(65, 75), DayRange.parse("65-75"))
        assertEquals(DayRange(65, 75), DayRange.parse(" 65 – 75 "))
        assertEquals("60", DayRange(60).format())
        assertEquals("65–75", DayRange(65, 75).format())
    }

    @Test
    fun `backwards zero too many days and words are refused`() {
        assertNull(DayRange.parse("75-65"))
        assertNull(DayRange.parse("0"))
        assertNull(DayRange.parse("366"))
        assertNull(DayRange.parse("60-"))
        assertNull(DayRange.parse("two weeks"))
        assertFailsWith<IllegalArgumentException> { DayRange(75, 65) }
    }
}
