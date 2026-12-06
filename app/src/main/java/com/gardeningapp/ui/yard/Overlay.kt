package com.gardeningapp.ui.yard

import androidx.annotation.StringRes
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.Square
import java.time.LocalDate

/** What sits on top of the map. Only one at a time, so sheets and selection can't disagree. */
sealed interface Overlay {
    data object None : Overlay

    data class Details(val square: Square) : Overlay

    data class Form(val form: PlantingForm) : Overlay

    data class Clear(val square: Square, val removedDate: LocalDate, @StringRes val errorRes: Int? = null) : Overlay

    data class AddBed(val form: AddBedForm) : Overlay

    data class RenameBed(val bedId: Long, val name: String) : Overlay
}
