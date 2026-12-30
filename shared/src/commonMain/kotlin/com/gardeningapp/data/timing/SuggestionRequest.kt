package com.gardeningapp.data.timing

import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing

/** A request for one planting's timing that is still out, or ended without one. */
sealed interface SuggestionRequest {
    data object Loading : SuggestionRequest

    /** Why it failed, with what was asked about, so it stops showing once the planting is something else. */
    data class Failed(val error: SuggestionError, val crop: String, val variety: String?, val sowing: Sowing) :
        SuggestionRequest {
        fun isFor(planting: Planting): Boolean =
            crop == planting.cropName && variety == planting.variety && sowing == planting.sowing
    }
}
