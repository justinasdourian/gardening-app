package com.gardeningapp.ui.components

import com.gardeningapp.data.BedMove
import com.gardeningapp.data.GardenUndo
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource

/**
 * A short note shown briefly at the bottom of the screen. [args] fill the string's placeholders: each is a [String],
 * an [Int], a [LocalDate] or a [MessageArg]. With [undo], it offers to take back what was just done.
 *
 * A message about a number of things has [pluralsRes] instead of text, and [quantity] picks the form.
 */
data class Message(
    val textRes: StringResource? = null,
    val args: List<Any> = emptyList(),
    val undo: GardenUndo? = null,
    val pluralsRes: PluralStringResource? = null,
    val quantity: Int = 0,
    /** A bed moved to another garden, which Undo puts back. */
    val bedMove: BedMove? = null,
) {
    val isUndoable: Boolean get() = undo != null || bedMove != null
}

/** An argument of a [Message] that needs resources to become text. */
sealed interface MessageArg {
    data class Text(val textRes: StringResource) : MessageArg

    /** Timing of a planned crop, whose dates aren't known yet: "21 days after sowing". */
    data class DaysAfterPlanting(val days: Int, val isSown: Boolean) : MessageArg
}
