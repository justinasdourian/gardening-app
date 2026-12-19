package com.gardeningapp.ui.planting

import androidx.annotation.StringRes
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import java.time.LocalDate

/** What sits on top of a bed close-up: a planting's sheets and dialogs. Only one at a time. */
sealed interface PlantingOverlay {
    data object None : PlantingOverlay

    data class Details(val plantingId: Long) : PlantingOverlay

    /** The full-screen notes editor for [plantingId]. */
    data class Notes(val plantingId: Long) : PlantingOverlay

    data class Form(val form: PlantingForm) : PlantingOverlay

    data class Clear(
        val plantingId: Long,
        val removedDate: LocalDate,
        val latestDate: LocalDate,
        /** What the clear sheet's notes field holds. It starts as the planting's notes. */
        val notes: String = "",
        /** The dialog was opened on a planned planting, so confirming cancels the plan rather than clearing it. */
        val isCancelingPlan: Boolean = false,
        @StringRes val errorRes: Int? = null,
    ) : PlantingOverlay

    /** Asks how much of [packet] is left after planting from it. [selected] starts at the packet's amount. */
    data class AmountLeft(val packet: SeedPacket, val selected: SeedAmount) : PlantingOverlay
}
