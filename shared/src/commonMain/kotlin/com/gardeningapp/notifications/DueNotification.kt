package com.gardeningapp.notifications

import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import kotlinx.datetime.LocalDate

/** One reminder to notify about. [due] is the day it falls due, which may be days after the day it notifies. */
data class DueNotification(val reminder: Reminder, val planting: Planting, val bedName: String, val due: LocalDate)
