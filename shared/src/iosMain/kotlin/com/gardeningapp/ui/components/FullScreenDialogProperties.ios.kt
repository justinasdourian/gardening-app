package com.gardeningapp.ui.components

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.DialogProperties

// Without its insets the dialog stops below the status bar, which would leave dark icons on the dimmed map.
@OptIn(ExperimentalComposeUiApi::class)
actual fun fullScreenDialogProperties(): DialogProperties =
    DialogProperties(usePlatformDefaultWidth = false, usePlatformInsets = false)
