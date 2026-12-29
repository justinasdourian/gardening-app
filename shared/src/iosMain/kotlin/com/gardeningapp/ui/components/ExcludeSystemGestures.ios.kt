package com.gardeningapp.ui.components

import androidx.compose.ui.Modifier

/** An iPhone's edge swipe only goes back while there is something to close, so there is nothing to keep off. */
actual fun Modifier.excludeSystemGestures(): Modifier = this
