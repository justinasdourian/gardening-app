package com.gardeningapp.ui.yard
import org.jetbrains.compose.resources.StringResource

/** What sits on top of the map. Only one at a time, so sheets and selection can't disagree. */
sealed interface Overlay {
    data object None : Overlay

    data class RenameBed(val bedId: Long, val name: String, val errorRes: StringResource? = null) : Overlay

    /** Asks to remove an empty bed. [hasHistory] decides whether the bed is archived or deleted. */
    data class RemoveBed(val bedId: Long, val hasHistory: Boolean) : Overlay

    /** Says [bedId] can't be removed while it still has plantings. */
    data class RemoveBlocked(val bedId: Long) : Overlay

    /** Asks which other garden [bedId] should move to. */
    data class MoveBed(val bedId: Long) : Overlay

    /** Says the yard already holds the most beds it can. */
    data object YardFull : Overlay
}
