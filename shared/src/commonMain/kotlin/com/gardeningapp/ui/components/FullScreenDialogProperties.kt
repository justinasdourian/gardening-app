package com.gardeningapp.ui.components

import androidx.compose.ui.window.DialogProperties

/** A dialog that covers the whole screen and handles the system bars itself. */
expect fun fullScreenDialogProperties(): DialogProperties
