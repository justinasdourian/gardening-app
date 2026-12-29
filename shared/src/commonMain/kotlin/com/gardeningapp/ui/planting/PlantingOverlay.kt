package com.gardeningapp.ui.planting

import com.gardeningapp.data.LastTime
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

/** What sits on top of the map: a planting's sheets and dialogs. Only one at a time. */
sealed interface PlantingOverlay {
    data object None : PlantingOverlay

    /** [lastTimes] is filled only right after planting: how long Thin and the like took last time. */
    data class Details(val plantingId: Long, val lastTimes: Map<ReminderType, LastTime> = emptyMap()) : PlantingOverlay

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
        /** The earliest it can have come out: her Start harvest day or her last logged harvest, or null. */
        val earliestDate: LocalDate? = null,
        val hasHarvests: Boolean = false,
        val errorRes: StringResource? = null,
        /** False when she asked from a To do line, so keeping the plan just closes. */
        val returnsToDetails: Boolean = true,
    ) : PlantingOverlay

    /**
     * Asks how much of [packet] is left after planting from it. [selected] starts at the packet's amount, and [next]
     * opens once it is answered or skipped.
     */
    data class AmountLeft(val packet: SeedPacket, val selected: SeedAmount, val next: PlantingOverlay = None) :
        PlantingOverlay
}

/** The plant or edit form this overlay shows or keeps waiting, if any. */
val PlantingOverlay.form: PlantingForm?
    get() = when (this) {
        is PlantingOverlay.Form -> form
        is PlantingOverlay.NewPacket -> form
        else -> null
    }
