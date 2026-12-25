package com.gardeningapp.data

/** A custom reminder in her own list, to add to other plantings: [days] after planting, repeating if [everyDays]. */
data class SavedReminder(val id: Long, val title: String, val days: Int, val everyDays: Int?)
