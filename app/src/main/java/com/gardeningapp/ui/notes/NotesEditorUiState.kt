package com.gardeningapp.ui.notes

import androidx.annotation.StringRes
import com.gardeningapp.data.notesLength

data class NotesEditorUiState(
    val isLoaded: Boolean = false,
    val cropName: String = "",
    val variety: String? = null,
    val bedName: String = "",
    /** The notes as last saved, so leaving only writes when something changed. */
    val savedNotes: String = "",
    val draft: String = "",
    @StringRes val errorRes: Int? = null,
    /** The editor has nothing left to do, so whoever shows it should close it. */
    val isFinished: Boolean = false,
) {
    val isDirty: Boolean get() = draft.trimEnd() != savedNotes.trimEnd()

    val characterCount: Int get() = notesLength(draft)

    /** The counter only shows near the limit, where it matters. */
    val isCounterShown: Boolean get() = characterCount > COUNTER_THRESHOLD

    companion object {
        const val COUNTER_THRESHOLD = 4_500
    }
}
