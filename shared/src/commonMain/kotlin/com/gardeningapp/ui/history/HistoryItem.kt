package com.gardeningapp.ui.history

import com.gardeningapp.data.Sowing
import kotlinx.datetime.LocalDate

/** One planting in the History list. */
data class HistoryItem(
    val plantingId: Long,
    val cropName: String,
    val variety: String?,
    val bedName: String,
    val plantedDate: LocalDate,
    /** Null while the crop is still growing. */
    val removedDate: LocalDate?,
    /** Up to the removal date, or up to today while growing. */
    val daysInGround: Int,
    /** The first line of the notes that has text, or null when there are no notes. */
    val notesPreview: String?,
    val sowing: Sowing,
    /** Still growing, and she's picking from it. */
    val isHarvesting: Boolean = false,
    /** Set when her gardens are mixed, so each row says which one it grew in. */
    val gardenName: String? = null,
)
