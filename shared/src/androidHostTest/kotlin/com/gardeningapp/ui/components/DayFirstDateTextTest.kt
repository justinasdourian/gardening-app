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
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

/**
 * [DateTextTest] in a language that puts the day first. It has its own Android version so it gets its own class loader:
 * [toDisplayString] keeps the locale it was first used in.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DayFirstDateTextTest {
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
    fun `dates read as before in French, which puts the day first`() {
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
            "5\u202F000",
        )

        ShadowSettings.set24HourTimeFormat(true)

        assertEquals(expected, texts("fr-FR"))
    }
}
