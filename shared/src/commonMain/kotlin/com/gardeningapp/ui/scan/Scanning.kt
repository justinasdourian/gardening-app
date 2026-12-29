package com.gardeningapp.ui.scan

import androidx.compose.runtime.Composable

/** Scanning packets with the camera, which each phone does its own way. Without it the Scan buttons are hidden. */
interface Scanning {
    /** The scanner for the screen that shows it. It keeps its state for as long as that screen's view models. */
    @Composable
    fun rememberScanner(): Scanner
}
