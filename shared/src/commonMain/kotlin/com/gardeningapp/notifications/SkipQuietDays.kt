package com.gardeningapp.notifications

import com.gardeningapp.data.minusDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime

/**
 * Records yesterday as run when nothing is waiting to catch up since [last], so a date that is added or switched on
 * after it passed never notifies.
 */
suspend fun NotificationStore.skipQuietDays(snapshot: NotificationSnapshot, last: LocalDate, today: LocalDate) {
    val yesterday = today.minusDays(1)
    if (last >= yesterday) return
    val waiting = NotificationPlan.toPost(snapshot, last, yesterday.atTime(NotificationPlan.TIME))
    if (waiting.isEmpty()) setLastRun(yesterday)
}
