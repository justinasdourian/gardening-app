package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * Calls [onBack] for the back button or gesture while [isEnabled]. Enable it only when there is something to close,
 * so an iPhone's edge swipe never fights with dragging the map.
 */
@Composable
fun BackHandler(isEnabled: Boolean = true, onBack: () -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isEnabled,
        onBackCompleted = onBack,
    )
}
