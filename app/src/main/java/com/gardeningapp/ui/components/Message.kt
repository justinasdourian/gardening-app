package com.gardeningapp.ui.components

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import com.gardeningapp.data.GardenUndo
import kotlinx.datetime.LocalDate

/**
 * A short note shown briefly at the bottom of the screen. [args] fill the string's placeholders: each is a [String],
 * an [Int], a [LocalDate] or a [MessageArg]. With [undo], it offers to take back what was just done.
 *
 * A message about a number of things has [pluralsRes] instead of text, and [quantity] picks the form.
 */
data class Message(
    @StringRes val textRes: Int = 0,
    val args: List<Any> = emptyList(),
    val undo: GardenUndo? = null,
    @PluralsRes val pluralsRes: Int = 0,
    val quantity: Int = 0,
)

/** An argument of a [Message] that needs resources to become text. */
sealed interface MessageArg {
    data class Text(@StringRes val textRes: Int) : MessageArg

    /** Timing of a planned crop, whose dates aren't known yet: "21 days after sowing". */
    data class DaysAfterPlanting(val days: Int, val isSown: Boolean) : MessageArg
}
