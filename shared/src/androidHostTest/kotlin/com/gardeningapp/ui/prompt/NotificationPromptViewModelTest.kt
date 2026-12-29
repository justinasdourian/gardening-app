package com.gardeningapp.ui.prompt

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.notifications.NotificationStore
import kotlin.test.assertFalse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationPromptViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val store = NotificationStore(InMemoryPreferences(), InMemoryPreferences())

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private fun viewModel(canAsk: Boolean) =
        NotificationPromptViewModel(store) { canAsk }.also { viewModels.put("prompt", it) }

    @Test
    fun `she is asked until she answers, then never again`() = runTest {
        val viewModel = viewModel(canAsk = true)
        viewModel.uiState.first { it.isNeeded }

        viewModel.answer()

        viewModel.uiState.first { !it.isNeeded }
        assertFalse(viewModel(canAsk = true).uiState.value.isNeeded)
    }

    @Test
    fun `nothing is asked where there is no permission to grant`() = runTest {
        assertFalse(viewModel(canAsk = false).uiState.value.isNeeded)
    }
}
