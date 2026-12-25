package com.gardeningapp.notifications

/**
 * Where a notification leads: a planting, and for "Remind me later" the reminder whose calendar to open.
 */
data class PlantingLink(val plantingId: Long, val laterReminderId: Long? = null)
