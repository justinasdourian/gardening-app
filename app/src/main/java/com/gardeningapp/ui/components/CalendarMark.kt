package com.gardeningapp.ui.components

/** One thing on a day of [MonthCalendar]. [isLater] fades a repeat that hasn't come round yet. */
data class CalendarMark(val cropName: String, val variety: String?, val isPlanned: Boolean, val isLater: Boolean)
