package com.gardeningapp.data

/**
 * Her usual timing for one built-in type, used for new plantings. For Plant and Harvest, [days] is how many days ahead
 * to notify; for Thin and Fertilize, days after planting. [everyDays] is null for a one-time reminder.
 */
data class UsualReminder(val type: ReminderType, val isOn: Boolean, val days: Int, val everyDays: Int? = null) {
    companion object {
        /** The app's defaults. Fertilize starts off, because many crops don't need it. */
        fun default(type: ReminderType): UsualReminder = when (type) {
            ReminderType.Plant, ReminderType.Harvest -> UsualReminder(type, isOn = true, days = 0)

            ReminderType.Thin -> UsualReminder(type, isOn = true, days = THIN_DAYS)

            ReminderType.Fertilize ->
                UsualReminder(type, isOn = false, days = FERTILIZE_DAYS, everyDays = FERTILIZE_EVERY_DAYS)

            ReminderType.Custom -> error("A custom reminder has no usual timing")
        }

        const val THIN_DAYS = 21
        const val FERTILIZE_DAYS = 28
        const val FERTILIZE_EVERY_DAYS = 14
    }
}
