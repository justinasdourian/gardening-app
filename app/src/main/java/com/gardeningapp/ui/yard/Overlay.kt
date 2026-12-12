package com.gardeningapp.ui.yard

import androidx.annotation.StringRes
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.Square
import java.time.LocalDate

/** What sits on top of the map. Only one at a time, so sheets and selection can't disagree. */
sealed interface Overlay {
    data object None : Overlay

    data class Details(val square: Square) : Overlay

    /** The full-screen notes editor for the planting in [square]. */
    data class Notes(val square: Square) : Overlay

    data class Form(val form: PlantingForm) : Overlay

    data class Clear(
        val square: Square,
        val removedDate: LocalDate,
        val latestDate: LocalDate,
        /** What the clear sheet's notes field holds. It starts as the planting's notes. */
        val notes: String = "",
        /** The dialog was opened on a planned planting, so confirming cancels the plan rather than clearing it. */
        val isCancelingPlan: Boolean = false,
        @StringRes val errorRes: Int? = null,
    ) : Overlay

    /** Asks how much of [packet] is left after planting from it. [selected] starts at the packet's amount. */
    data class AmountLeft(val packet: SeedPacket, val selected: SeedAmount) : Overlay

    data class AddBed(val form: AddBedForm) : Overlay

    data class RenameBed(val bedId: Long, val name: String, @StringRes val errorRes: Int? = null) : Overlay

    /** Asks to remove an empty bed. [hasHistory] decides whether the bed is archived or deleted. */
    data class RemoveBed(val bedId: Long, val hasHistory: Boolean) : Overlay

    /** Says [bedId] can't be removed while squares in it have crops. */
    data class RemoveBlocked(val bedId: Long) : Overlay

    /** Says the yard already holds the most beds it can. */
    data object YardFull : Overlay
}
