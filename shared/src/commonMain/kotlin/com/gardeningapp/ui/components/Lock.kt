package com.gardeningapp.ui.components

/** Guards state that more than one thread reads. */
internal expect class Lock() {
    fun <T> withLock(action: () -> T): T
}
