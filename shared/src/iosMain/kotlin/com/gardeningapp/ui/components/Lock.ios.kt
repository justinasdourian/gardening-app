package com.gardeningapp.ui.components

import platform.Foundation.NSRecursiveLock

internal actual class Lock {
    private val lock = NSRecursiveLock()

    actual fun <T> withLock(action: () -> T): T {
        lock.lock()
        return try {
            action()
        } finally {
            lock.unlock()
        }
    }
}
