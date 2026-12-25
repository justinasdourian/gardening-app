package com.gardeningapp.ui.components

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

@Composable
actual fun SystemBarIcons(areStatusIconsWhite: Boolean) {
    val view = LocalView.current
    val dialogWindow = (view.parent as? DialogWindowProvider)?.window
    if (dialogWindow != null) {
        // A dialog window doesn't inherit the activity's system bar style.
        SideEffect {
            val controller = WindowCompat.getInsetsController(dialogWindow, view)
            controller.isAppearanceLightStatusBars = !areStatusIconsWhite
            controller.isAppearanceLightNavigationBars = true
        }
        return
    }
    DisposableEffect(view, areStatusIconsWhite) {
        // Previews and other hosts that aren't an activity have no status bar to change.
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = !areStatusIconsWhite
        onDispose { controller?.isAppearanceLightStatusBars = true }
    }
}
