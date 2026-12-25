package com.gardeningapp.ui.harvests

import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import kotlinx.datetime.LocalDate

/** What the log or edit sheet holds. */
data class HarvestForm(
    val plantingId: Long,
    /** The harvest being edited, or null when logging a new one. */
    val harvestId: Long?,
    val date: LocalDate,
    val details: String = "",
    /** The "Clear planting" switch. It counts only while [offersClear]. */
    val isClearing: Boolean = false,
    val isSaving: Boolean = false,
) {
    val isEditing: Boolean get() = harvestId != null

    /**
     * Whether the switch shows: for a new harvest of a planting still in the ground, when none of [harvests] is later
     * than [date], since the crop was still in the bed then. Once saved, this harvest is logged, so her Start harvest day
     * doesn't limit the clear date.
     */
    fun offersClear(planting: Planting, harvests: List<Harvest>): Boolean =
        !isEditing && planting.isActive && harvests.none { it.date > date }

    fun willClear(planting: Planting, harvests: List<Harvest>): Boolean = isClearing && offersClear(planting, harvests)
}
