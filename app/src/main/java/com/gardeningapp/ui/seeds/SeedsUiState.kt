package com.gardeningapp.ui.seeds

data class SeedsUiState(
    /** False until the first read of the database finishes, so a full Seeds tab never flashes as empty. */
    val isLoaded: Boolean = false,
    /** What is typed in the search field. */
    val query: String = "",
    /** Whether any packet exists, used up or not, whatever the search says. */
    val hasPackets: Boolean = false,
    /** What the list shows for [query]. */
    val list: SeedList = SeedList(emptyList(), hiddenUsedUp = 0),
    /** This year, for the packets' ages. */
    val currentYear: Int = 0,
)
