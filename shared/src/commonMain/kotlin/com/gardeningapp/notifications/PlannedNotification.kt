package com.gardeningapp.notifications

import kotlinx.datetime.LocalDateTime

/** A notification to show [at] a local time. */
data class PlannedNotification(val at: LocalDateTime, val item: DueNotification)
