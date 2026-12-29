package com.gardeningapp.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Preferences that never touch a file. Windows can refuse the rename a real [DataStore] saves with while a view model
 * is reading the file, which made tests flaky.
 */
class InMemoryPreferences : DataStore<Preferences> {
    private val stored = MutableStateFlow(emptyPreferences())
    private val writes = Mutex()

    override val data: Flow<Preferences> = stored

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        writes.withLock { transform(stored.value).toPreferences().also { stored.value = it } }
}
