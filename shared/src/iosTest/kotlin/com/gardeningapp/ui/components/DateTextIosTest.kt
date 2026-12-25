package com.gardeningapp.ui.components

import androidx.compose.ui.text.intl.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import platform.Foundation.NSLocale

/** The iPhone writes each kind of date text as Android's DateTextTest and DayFirstDateTextTest pin it. */
class DateTextIosTest {
    private val date = LocalDate(2026, 7, 6)

    private fun texts(tag: String, is24Hour: Boolean): List<String> {
        val phone = NSLocale(localeIdentifier = tag)
        val locale = Locale(tag)
        return listOf(
            shortDateText(date, withYear = false, phone),
            shortDateText(date, withYear = true, phone),
            dayDateText(date, withYear = false, phone),
            dayDateText(date, withYear = true, phone),
            displayText(date, phone),
            YearMonth(2026, 7).toTitle(locale),
            DayOfWeek.MONDAY.toShortName(locale),
            Month.JULY.toFullName(locale),
            // Apple puts a narrow no-break space before AM. Android's test machine writes a plain one.
            LocalTime(10, 0).toTimeOfDay(is24Hour, locale).replace('\u202F', ' '),
        )
    }

    @Test
    fun `dates read as on Android in US English`() {
        val expected = listOf(
            "Jul 6",
            "Jul 6, 2026",
            "Mon, Jul 6",
            "Mon, Jul 6, 2026",
            "Jul 6, 2026",
            "July 2026",
            "Mon",
            "July",
            "10 AM",
        )

        assertEquals(expected, texts("en-US", is24Hour = false))
    }

    @Test
    fun `dates read as on Android in French`() {
        val expected = listOf(
            "6 juil.",
            "6 juil. 2026",
            "lun. 6 juil.",
            "lun. 6 juil. 2026",
            "6 juil. 2026",
            "juillet 2026",
            "lun.",
            "juillet",
            "10:00",
        )

        assertEquals(expected, texts("fr-FR", is24Hour = true))
    }

    @Test
    fun `the week starts on Sunday in the US and on Monday in France`() {
        assertEquals(DayOfWeek.SUNDAY, firstDayOfWeek(Locale("en-US")))
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(Locale("fr-FR")))
    }
}
