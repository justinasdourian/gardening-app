package com.gardeningapp.ui.components

internal actual class Lock {
    actual fun <T> withLock(action: () -> T): T = synchronized(this, action)
}
