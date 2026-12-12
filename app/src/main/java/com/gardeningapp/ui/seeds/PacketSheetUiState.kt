package com.gardeningapp.ui.seeds

import com.gardeningapp.data.PacketDetails

/** The packet sheet. [details] is null until the first read, and again once the packet is deleted. */
data class PacketSheetUiState(
    val details: PacketDetails? = null,
    /** True once the packet has been read, so a deleted packet can tell the sheet to close. */
    val isLoaded: Boolean = false,
    /** This year, for the packet's age. */
    val currentYear: Int = 0,
) {
    /** A packet that something went in the ground from stays, so its history keeps its seeds. */
    val canDelete: Boolean get() = details?.plantedFrom?.isEmpty() == true

    val isGone: Boolean get() = isLoaded && details == null
}
