package com.gardeningapp.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.net.toUri
import com.gardeningapp.MainActivity
import kotlinx.datetime.LocalDate

/** What each tap on a notification does. Android tells them apart by their request code and data. */
internal class NotificationIntents(private val context: Context) {
    fun openApp(): PendingIntent = activity(0, Intent(context, MainActivity::class.java))

    fun open(reminderId: Long, plantingId: Long): PendingIntent =
        activity(code(reminderId, OPEN), target(reminderId, OPEN).putPlantingLink(PlantingLink(plantingId)))

    fun later(reminderId: Long, plantingId: Long): PendingIntent = activity(
        code(reminderId, LATER),
        target(reminderId, LATER).putPlantingLink(PlantingLink(plantingId, reminderId)),
    )

    /** [due] is the date the notification spoke of, so a second tap can tell the round was already answered. */
    fun done(reminderId: Long, due: LocalDate): PendingIntent =
        broadcast(reminderId, DONE, ReminderActionReceiver.ACTION_DONE) {
            putExtra(ReminderActionReceiver.EXTRA_DUE, due.toString())
        }

    fun undo(reminderId: Long, undo: Bundle): PendingIntent =
        broadcast(reminderId, UNDO, ReminderActionReceiver.ACTION_UNDO) {
            putExtra(ReminderActionReceiver.EXTRA_UNDO, undo)
        }

    private fun target(reminderId: Long, slot: Int): Intent = Intent(context, MainActivity::class.java)
        .setData("heirloom://reminder/$reminderId/$slot".toUri())

    private fun activity(code: Int, intent: Intent): PendingIntent = PendingIntent.getActivity(
        context,
        code,
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun broadcast(reminderId: Long, slot: Int, action: String, extras: Intent.() -> Unit): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java)
            .setAction(action)
            .setData("heirloom://reminder/$reminderId/$slot".toUri())
            .putExtra(ReminderActionReceiver.EXTRA_REMINDER_ID, reminderId)
            .apply(extras)
        return PendingIntent.getBroadcast(
            context,
            code(reminderId, slot),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun code(reminderId: Long, slot: Int): Int = reminderId.toInt() * SLOTS + slot

    private companion object {
        const val OPEN = 0
        const val DONE = 1
        const val LATER = 2
        const val UNDO = 3
        const val SLOTS = 4
    }
}
