package com.gardeningapp.ui.history

import com.gardeningapp.data.Sowing
import java.time.LocalDate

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
)
