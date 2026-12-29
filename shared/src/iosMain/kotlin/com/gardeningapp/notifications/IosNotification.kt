package com.gardeningapp.notifications

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/**
 * One notification as the iPhone holds it. [at] is when it shows, or null for at once. A [isQuiet] one makes no sound
 * and no banner. [undo] is what its Undo button takes back, as text.
 */
internal data class IosNotification(
    val id: String,
    val title: String,
    val body: String,
    val category: ReminderCategory?,
    val thread: String?,
    val reminderId: Long,
    val plantingId: Long,
    val due: LocalDate,
    val at: LocalDateTime? = null,
    val isQuiet: Boolean = false,
    val undo: String? = null,
) {
    companion object {
        const val REMINDER = "reminder:"
        const val RESULT = "result:"

        fun reminderId(reminderId: Long, due: LocalDate): String = "$REMINDER$reminderId:$due"

        fun resultId(reminderId: Long): String = "$RESULT$reminderId"
    }
}
