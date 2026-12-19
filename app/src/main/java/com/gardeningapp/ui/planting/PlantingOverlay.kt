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

    /**
     * The full-screen Add a packet form, opened from [form]'s "From your seeds". [form] waits here so nothing
     * typed is lost. [openCount] gives each opening its own, empty packet form.
     */
    data class NewPacket(val form: PlantingForm, val openCount: Int) : PlantingOverlay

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

/** The plant or edit form this overlay shows or keeps waiting, if any. */
val PlantingOverlay.form: PlantingForm?
    get() = when (this) {
        is PlantingOverlay.Form -> form
        is PlantingOverlay.NewPacket -> form
        else -> null
    }
