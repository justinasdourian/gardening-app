package com.gardeningapp.ui.harvests

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow

/**
 * Where the top of the message is in its window, in pixels, for the basket to rest on. NaN until one has shown.
 * The layer reads it on every frame, as the tray under the message can grow.
 */
class AnimationAnchor {
    var messageTop: Float by mutableFloatStateOf(Float.NaN)
        private set

    /** Put this on the message host, inside its padding. */
    fun Modifier.marksMessage(): Modifier = onGloballyPositioned {
        if (it.size.height > 0) messageTop = it.positionInWindow().y
    }
}
