package com.gardeningapp.notifications

import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.UsualReminder

/** What deciding on notifications reads: every bed's reminders, plantings and settings at one moment. */
data class NotificationSnapshot(
    /** Her Notifications switch. */
    val isOn: Boolean,
    val reminders: List<Reminder>,
    val plantings: Map<Long, Planting>,
    /** Bed names by bed id. */
    val bedNames: Map<Long, String>,
    val usual: Map<ReminderType, UsualReminder>,
)
