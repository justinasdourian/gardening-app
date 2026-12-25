package com.gardeningapp.ui.components

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.ui.text.intl.Locale
import androidx.test.core.app.ApplicationProvider
import java.util.Locale as JavaLocale
import kotlin.test.assertEquals
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Pins each kind of date text to what the app showed before it moved off `java.time`. */
@RunWith(RobolectricTestRunner::class)
class DateTextTest {
    private val phoneLocale = JavaLocale.getDefault()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val date = LocalDate(2026, 7, 6)

    @After
    fun restoreLocale() = JavaLocale.setDefault(phoneLocale)

    private fun texts(tag: String): List<String> {
        JavaLocale.setDefault(JavaLocale.forLanguageTag(tag))
        val locale = Locale(tag)
        return listOf(
            date.toShortDate(withYear = false),
            date.toShortDate(withYear = true),
            date.toDayDate(withYear = false),
            date.toDayDate(withYear = true),
            date.toDisplayString(),
            YearMonth(2026, 7).toTitle(locale),
            DayOfWeek.MONDAY.toShortName(locale),
            Month.JULY.toFullName(locale),
            LocalTime(10, 0).toTimeOfDay(DateFormat.is24HourFormat(context), locale),
            5000.toWholeNumber(),
        )
    }

    @Test
    fun `dates read as before in US English`() {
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
            "5,000",
        )

        assertEquals(expected, texts("en-US"))
    }

    @Test
    fun `the week starts on Sunday in the US and on Monday in France`() {
        assertEquals(DayOfWeek.SUNDAY, firstDayOfWeek(Locale("en-US")))
        assertEquals(DayOfWeek.MONDAY, firstDayOfWeek(Locale("fr-FR")))
    }
}
