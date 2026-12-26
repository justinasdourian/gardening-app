package com.gardeningapp.notifications

/** Which buttons a notification has. [identifier] is what iOS knows the set by. */
internal enum class ReminderCategory(val identifier: String) {
    Plant("plant"),
    Harvest("harvest"),
    Task("task"),
    Result("result"),
}
