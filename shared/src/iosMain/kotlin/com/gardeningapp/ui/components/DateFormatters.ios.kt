package com.gardeningapp.ui.components

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeZoneForSecondsFromGMT

/** A formatter for dates and times with no zone, which are written as UTC. */
internal fun utcFormatter(locale: NSLocale): NSDateFormatter {
    val formatter = NSDateFormatter()
    formatter.locale = locale
    // Android writes every date in the Gregorian calendar, whatever the phone's is.
    formatter.calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
    formatter.timeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)
    return formatter
}

/** A formatter for the fields of [template], in the order [locale] writes them. */
internal fun templateFormatter(template: String, locale: NSLocale): NSDateFormatter {
    val formatter = utcFormatter(locale)
    formatter.dateFormat = requireNotNull(NSDateFormatter.dateFormatFromTemplate(template, 0u, locale)) {
        "No pattern for $template"
    }
    return formatter
}

internal fun LocalDate.toNSDate(): NSDate =
    NSDate.dateWithTimeIntervalSince1970(atStartOfDayIn(TimeZone.UTC).epochSeconds.toDouble())
