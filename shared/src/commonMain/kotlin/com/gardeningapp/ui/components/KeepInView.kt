package com.gardeningapp.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged

/**
 * Keeps all of a field on screen while it has focus, in the column that scrolls with [scroll]. The keyboard shrinks
 * that column after the field takes focus, which would otherwise leave the field's lower part cut off.
 */
@Composable
internal fun Modifier.keepInViewWhileFocused(scroll: ScrollState): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    LaunchedEffect(isFocused, scroll.viewportSize) { if (isFocused) requester.bringIntoView() }
    return bringIntoViewRequester(requester).onFocusChanged { isFocused = it.hasFocus }
}
