package com.gardeningapp.ui.harvests

import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import java.time.LocalDate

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
     * Whether the switch shows: for a new harvest of a planting still in the ground, when neither her Start harvest day
     * nor any of [harvests] is later than [date], since the crop was still in the bed then.
     */
    fun offersClear(planting: Planting, harvests: List<Harvest>): Boolean {
        val started = planting.ownHarvestStartDate
        return !isEditing && planting.isActive && harvests.none { it.date > date } &&
            (started == null || date >= started)
    }

    fun willClear(planting: Planting, harvests: List<Harvest>): Boolean = isClearing && offersClear(planting, harvests)
}
