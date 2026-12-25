package com.gardeningapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking

/**
 * Clears the store and waits for each view model's work to end. A view model that watches the database can
 * still be resuming on a Room thread after [ViewModelStore.clear], and resetting Main then fails a later test.
 */
fun ViewModelStore.clearAndAwait() {
    val jobs = keys().mapNotNull { key -> get(key) }.map { viewModel: ViewModel ->
        viewModel.viewModelScope.coroutineContext.job
    }
    clear()
    runBlocking { jobs.forEach { it.join() } }
}
