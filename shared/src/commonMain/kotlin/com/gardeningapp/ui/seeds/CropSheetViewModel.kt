package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.data.CropNameTakenException
import com.gardeningapp.data.CropRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CropSheetViewModel(private val crops: CropRepository, private val cropId: Long) : ViewModel() {
    val uiState: StateFlow<CropSheetUiState> = combine(crops.observeCropDetails(cropId), crops.observeCropNames()) {
            details,
            names,
        ->
        CropSheetUiState(details = details, isLoaded = true, cropNames = names)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CropSheetUiState())

    /** Renames the crop everywhere, then calls [onRenameDone]. A name another crop took meanwhile changes nothing. */
    fun rename(name: String, onRenameDone: () -> Unit) {
        viewModelScope.launch {
            try {
                crops.renameCrop(cropId, name)
                onRenameDone()
            } catch (_: CropNameTakenException) {
                // The dialog already refuses taken names, so this is a rename racing another change.
            }
        }
    }

    companion object {
        fun factory(cropId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                CropSheetViewModel((app as GardenApplication).container.repository.crops, cropId)
            }
        }
    }
}
