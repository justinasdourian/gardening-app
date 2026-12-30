package com.gardeningapp.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLocale
import com.gardeningapp.data.currentDate
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_when_date
import com.gardeningapp.shared.resources.account_when_today
import com.gardeningapp.shared.resources.account_when_yesterday
import com.gardeningapp.ui.components.is24HourClock
import com.gardeningapp.ui.components.toClockTime
import com.gardeningapp.ui.components.toShortDate
import kotlin.time.Instant
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** When something was saved, such as "today at 9:41 AM". */
@Composable
fun savedTime(at: Instant): String {
    val local = at.toLocalDateTime(TimeZoneContext.System.currentTimeZone())
    val time = local.time.toClockTime(is24HourClock(), LocalLocale.current)
    val today = currentDate()
    return when (local.date.daysUntil(today)) {
        0 -> stringResource(Res.string.account_when_today, time)

        1 -> stringResource(Res.string.account_when_yesterday, time)

        else -> stringResource(
            Res.string.account_when_date,
            local.date.toShortDate(withYear = local.date.year != today.year),
            time,
        )
    }
}
