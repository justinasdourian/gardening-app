package com.gardeningapp.ui.prompt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.GardenApplication
import com.gardeningapp.notifications.NotificationPermission
import com.gardeningapp.notifications.NotificationStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [canAsk] reads whether the phone has a notification permission left to grant. */
class NotificationPromptViewModel(private val store: NotificationStore, canAsk: () -> Boolean) : ViewModel() {
    val uiState: StateFlow<NotificationPromptUiState> = store.hasAsked
        .map { NotificationPromptUiState(isNeeded = !it && canAsk()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, NotificationPromptUiState())

    /** She answered, one way or the other. It is asked only once. */
    fun answer() {
        viewModelScope.launch { store.markAsked() }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val garden = app as GardenApplication
                NotificationPromptViewModel(garden.container.notificationStore) {
                    NotificationPermission.canAsk(garden)
                }
            }
        }
    }
}
