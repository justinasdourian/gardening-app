package com.gardeningapp.ui.reminders

import com.gardeningapp.data.GardenUndo
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_message_n_custom_done
import com.gardeningapp.shared.resources.reminder_message_n_fertilized
import com.gardeningapp.shared.resources.reminder_message_n_harvests
import com.gardeningapp.shared.resources.reminder_message_n_planted
import com.gardeningapp.shared.resources.reminder_message_n_thinned
import com.gardeningapp.ui.components.Message

/** What to say after [count] reminders like [first] were marked done together. */
internal fun groupDoneMessage(first: Reminder, count: Int, undo: GardenUndo): Message {
    val plurals = when (first.type) {
        ReminderType.Plant -> Res.plurals.reminder_message_n_planted
        ReminderType.Harvest -> Res.plurals.reminder_message_n_harvests
        ReminderType.Thin -> Res.plurals.reminder_message_n_thinned
        ReminderType.Fertilize -> Res.plurals.reminder_message_n_fertilized
        ReminderType.Custom -> Res.plurals.reminder_message_n_custom_done
    }
    val args: List<Any> = if (first.type == ReminderType.Custom) listOf(first.titleArg, count) else listOf(count)
    return Message(args = args, undo = undo, pluralsRes = plurals, quantity = count)
}
