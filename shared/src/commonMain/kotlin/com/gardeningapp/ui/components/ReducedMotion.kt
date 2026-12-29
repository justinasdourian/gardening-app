package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable

/** True when the phone's animations are turned off, so motion should jump to its end state. */
@Composable
expect fun rememberIsReducedMotion(): Boolean
