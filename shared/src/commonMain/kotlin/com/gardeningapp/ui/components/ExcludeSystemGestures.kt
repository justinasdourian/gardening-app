package com.gardeningapp.ui.components

import androidx.compose.ui.Modifier

/** Keeps the phone's own edge gestures, such as Android's back swipe, off this area. */
expect fun Modifier.excludeSystemGestures(): Modifier
