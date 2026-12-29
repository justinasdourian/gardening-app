package com.gardeningapp.ui.harvests

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/** Ends [animation] at the first touch, which still does what it was going to do: it isn't consumed. */
@Composable
fun Modifier.endOnTouch(animation: HarvestAnimation?, onEnd: (Long) -> Unit): Modifier {
    val current by rememberUpdatedState(animation)
    val currentOnEnd by rememberUpdatedState(onEnd)
    return pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            current?.let { currentOnEnd(it.id) }
        }
    }
}
