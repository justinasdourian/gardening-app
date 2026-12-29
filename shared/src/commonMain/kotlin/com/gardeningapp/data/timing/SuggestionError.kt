package com.gardeningapp.data.timing

/** Why there is no suggestion. */
enum class SuggestionError {
    Offline,

    /** The service is down, busy, over everyone's limit or answered with something unusable. */
    Unavailable,

    /** Her own limit for the day. */
    DailyLimit,

    NotACrop,
}
