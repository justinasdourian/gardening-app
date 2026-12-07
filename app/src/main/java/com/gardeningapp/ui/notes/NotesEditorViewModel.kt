package com.gardeningapp.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.R
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.limitNotes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Edits the notes of one planting. Saving is explicit, and leaving with unsaved edits asks first. */
class NotesEditorViewModel(private val repository: GardenRepository, private val plantingId: Long) : ViewModel() {
    private val state = MutableStateFlow(NotesEditorUiState())
    val uiState: StateFlow<NotesEditorUiState> = state.asStateFlow()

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

    fun save() {
        val current = state.value
        if (!current.isLoaded || current.isSaving) return
        state.update { it.copy(isSaving = true, errorRes = null) }
        viewModelScope.launch {
            try {
                repository.updateNotes(plantingId, current.draft)
                state.update { it.copy(isSaving = false, isFinished = true) }
            } catch (e: IllegalArgumentException) {
                failSave()
            } catch (e: IllegalStateException) {
                failSave()
            }
        }
    }

    /** Closes straight away when nothing changed, and asks before throwing edits away. */
    fun requestClose() = state.update { if (it.isDirty) it.copy(isDiscardAsked = true) else it.copy(isFinished = true) }

    fun keepEditing() = state.update { it.copy(isDiscardAsked = false) }

    fun discard() = state.update { it.copy(isDiscardAsked = false, isFinished = true) }

    private fun failSave() {
        state.update { it.copy(isSaving = false, errorRes = R.string.error_notes_save_failed) }
    }

    companion object {
        fun factory(plantingId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                NotesEditorViewModel((app as GardenApplication).repository, plantingId)
            }
        }
    }
}
