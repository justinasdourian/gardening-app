package com.gardeningapp.ui.timing

import com.gardeningapp.data.timing.SuggestionRequest
import com.gardeningapp.ui.components.ZoneFormState

/** What the map and To do know about timing suggestions. */
data class TimingState(
    /** Her switch. False until it is read, so the button never flashes. */
    val isOn: Boolean = false,
    /** Requests still out or failed, by planting id. */
    val requests: Map<Long, SuggestionRequest> = emptyMap(),
    /** The first-use sheet, or null while it is closed. */
    val zoneForm: ZoneFormState? = null,
)
