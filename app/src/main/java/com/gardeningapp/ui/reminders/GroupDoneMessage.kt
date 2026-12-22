package com.gardeningapp.ui.reminders

import com.gardeningapp.R
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.ReminderUndo
import com.gardeningapp.ui.components.Message

/** What to say after [count] reminders like [first] were marked done together. */
internal fun groupDoneMessage(first: Reminder, count: Int, undo: ReminderUndo): Message {
    val plurals = when (first.type) {
        ReminderType.Plant -> R.plurals.reminder_message_n_planted
        ReminderType.Harvest -> R.plurals.reminder_message_n_harvests
        ReminderType.Thin -> R.plurals.reminder_message_n_thinned
        ReminderType.Fertilize -> R.plurals.reminder_message_n_fertilized
        ReminderType.Custom -> R.plurals.reminder_message_n_custom_done
    }
    val args: List<Any> = if (first.type == ReminderType.Custom) listOf(first.titleArg, count) else listOf(count)
    return Message(args = args, undo = undo, pluralsRes = plurals, quantity = count)
}
