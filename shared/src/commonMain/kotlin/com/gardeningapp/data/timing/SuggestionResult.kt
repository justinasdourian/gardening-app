package com.gardeningapp.data.timing

import com.gardeningapp.data.GardenUndo

/** How a request for a suggestion ended. */
sealed interface SuggestionResult {
    /** The dates are saved. [undo] takes them back; the answer stays saved on the phone. */
    data class Added(val undo: GardenUndo) : SuggestionResult

    data class Failed(val error: SuggestionError) : SuggestionResult

    /** There is no zone yet, so ask for her ZIP code first. */
    data object NoZone : SuggestionResult

    /** While it loaded, the planting was cleared or became something else, so nothing was changed. */
    data object Gone : SuggestionResult
}
