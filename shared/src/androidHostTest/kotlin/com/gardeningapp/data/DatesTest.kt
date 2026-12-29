package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import org.junit.Test

class DatesTest {
    @Test
    fun `adding a month to January 31 lands on the last day of February`() {
        assertEquals(LocalDate(2026, 2, 28), LocalDate(2026, 1, 31).plusMonths(1))
        assertEquals(LocalDate(2028, 2, 29), LocalDate(2028, 1, 31).plusMonths(1))
    }

    @Test
    fun `counting days crosses February 29`() {
        assertEquals(LocalDate(2028, 3, 1), LocalDate(2028, 2, 28).plusDays(2))
        assertEquals(LocalDate(2028, 2, 29), LocalDate(2028, 3, 1).minusDays(1))
    }

    @Test
    fun `months move across a year's end`() {
        assertEquals(YearMonth(2027, 1), YearMonth(2026, 12).plusMonths(1))
        assertEquals(YearMonth(2026, 12), YearMonth(2027, 1).minusMonths(1))
    }

    @Test
    fun `a date is stored as the same text Java wrote`() {
        val written = java.time.LocalDate.of(2026, 4, 5).toString()

        val read = Converters().textToLocalDate(written)

        assertEquals(LocalDate(2026, 4, 5), read)
        assertEquals(written, Converters().localDateToText(read))
    }
}
