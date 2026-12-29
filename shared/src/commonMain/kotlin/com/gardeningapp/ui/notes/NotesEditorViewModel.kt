package com.gardeningapp.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.AppContainer
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.limitNotes
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.error_notes_save_failed
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Edits the notes of one planting. Leaving the editor by any route saves them. */
class NotesEditorViewModel(private val repository: GardenRepository, private val plantingId: Long) : ViewModel() {
    private val state = MutableStateFlow(NotesEditorUiState())
    val uiState: StateFlow<NotesEditorUiState> = state.asStateFlow()
    private val writes = Mutex()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val entry = repository.observeHistoryEntry(plantingId).first()
        if (entry == null) {
            state.update { it.copy(isFinished = true) }
            return
        }
        val notes = entry.planting.notes.orEmpty()
        state.value = NotesEditorUiState(
            isLoaded = true,
            cropName = entry.planting.cropName,
            variety = entry.planting.variety,
            bedName = entry.bedName,
            savedNotes = notes,
            draft = notes,
        )
    }

    fun updateDraft(text: String) = state.update { it.copy(draft = limitNotes(text), errorRes = null) }

    /**
     * Saves the draft and finishes. After a failed save the editor stays open to say so, and closing it again
     * leaves without saving, so a save that can't succeed never traps the user.
     */
    fun close() {
        if (state.value.errorRes != null) {
            state.update { it.copy(isFinished = true) }
            return
        }
        viewModelScope.launch {
            if (persistDraft()) state.update { it.copy(isFinished = true) }
        }
    }

    /** Saves the draft and stays open, for when the editor is left without being closed. */
    fun saveDraft() {
        // The screen may be closing for good, which would otherwise cancel the write.
        viewModelScope.launch { withContext(NonCancellable) { persistDraft() } }
    }

    // One write at a time, each of the latest draft, so an older save can't land on top of a newer one.
    private suspend fun persistDraft(): Boolean = writes.withLock {
        val current = state.value
        if (!current.isLoaded || !current.isDirty) return@withLock true
        try {
            repository.updateNotes(plantingId, current.draft)
            state.update { it.copy(savedNotes = current.draft) }
            true
        } catch (e: IllegalArgumentException) {
            failSave()
            false
        } catch (e: IllegalStateException) {
            failSave()
            false
        }
    }

    private fun failSave() {
        state.update { it.copy(errorRes = Res.string.error_notes_save_failed) }
    }

    companion object {
        fun factory(container: AppContainer, plantingId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                NotesEditorViewModel(container.repository, plantingId)
            }
        }
    }
}
