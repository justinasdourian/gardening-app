package com.gardeningapp.notifications

import android.content.Intent

private const val PLANTING_ID = "plantingId"
private const val REMINDER_ID = "reminderId"

/**
 * Where a notification leads: a planting, and for "Remind me later" the reminder whose calendar to open.
 */
data class PlantingLink(val plantingId: Long, val laterReminderId: Long? = null)

fun Intent.putPlantingLink(link: PlantingLink): Intent {
    putExtra(PLANTING_ID, link.plantingId)
    link.laterReminderId?.let { putExtra(REMINDER_ID, it) }
    return this
}

/** The link a notification put on this intent, or null for any other start. */
fun Intent.plantingLink(): PlantingLink? {
    if (!hasExtra(PLANTING_ID)) return null
    val later = if (hasExtra(REMINDER_ID)) getLongExtra(REMINDER_ID, 0) else null
    return PlantingLink(getLongExtra(PLANTING_ID, 0), later)
}
