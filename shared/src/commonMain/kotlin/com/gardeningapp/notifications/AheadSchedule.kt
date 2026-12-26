package com.gardeningapp.notifications

import com.gardeningapp.data.minusDays
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime

/**
 * The bookkeeping for a phone that shows notifications scheduled ahead, without running the app, as the iPhone does.
 * It keeps [NotificationStore] as Android's alarm runs would have. See docs/decisions/ios.md.
 */
class AheadSchedule(private val store: NotificationStore) {
    /**
     * Records the days whose notifications have shown since the last [plan]. Call it before planning, and before a
     * change that would alter what those days showed.
     */
    suspend fun settle(snapshot: NotificationSnapshot, now: LocalDateTime) {
        val armed = store.armedAt() ?: return
        if (armed > now) return
        val last = store.lastRun()
        val shown = NotificationPlan.upcoming(snapshot, last, armed.date.atTime(LocalTime(0, 0)))
            .lastOrNull { it.at <= now }
            ?: return
        store.setLastRun(shown.at.date)
    }

    /** What to schedule from [now] on, remembering when the first one shows. */
    suspend fun plan(snapshot: NotificationSnapshot, now: LocalDateTime): List<PlannedNotification> {
        val today = now.date
        val last = store.lastRun() ?: today.minusDays(1).also { store.setLastRun(it) }
        store.skipQuietDays(snapshot, last, today)
        val planned = NotificationPlan.upcoming(snapshot, store.lastRun(), now)
        store.setArmedAt(planned.firstOrNull()?.at)
        return planned
    }
}
