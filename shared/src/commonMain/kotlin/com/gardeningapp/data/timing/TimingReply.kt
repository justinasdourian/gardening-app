package com.gardeningapp.data.timing

/** What the service answered. */
sealed interface TimingReply {
    data class Found(val suggestion: TimingSuggestion) : TimingReply

    data class Failed(val error: SuggestionError) : TimingReply
}
