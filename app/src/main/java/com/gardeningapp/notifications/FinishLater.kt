package com.gardeningapp.notifications

import android.content.BroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Keeps the process alive until [block] ends. A receiver has about 10 seconds. */
internal fun BroadcastReceiver.finishLater(scope: CoroutineScope, block: suspend () -> Unit) {
    // Null when a test calls onReceive itself.
    val pending = goAsync()
    scope.launch {
        try {
            block()
        } finally {
            pending?.finish()
        }
    }
}
