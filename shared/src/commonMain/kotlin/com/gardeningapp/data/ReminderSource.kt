package com.gardeningapp.data

/** Where a reminder's starting days came from. [stored] is the name kept in the database. */
enum class ReminderSource(val stored: String) {
    Packet("PACKET"),
    Usual("USUAL"),
    Her("HER"),

    /** From a timing suggestion. */
    Suggested("SUGGESTED"),
}
