package com.gardeningapp.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** One screen's scanning: the camera when it is open, and what it last read. */
interface Scanner {
    /** Whether this phone has a camera to scan with. */
    val canScan: Boolean

    /** Whether the camera is showing in place of the screen. */
    val isOpen: Boolean

    val result: ScanResult?

    fun start()

    fun retake(side: PacketSide)

    fun scanAgain()

    fun discard()

    /** The camera. [onTypeIn] is for a packet that couldn't be read. */
    @Composable
    fun Camera(toast: String?, onTypeIn: () -> Unit, modifier: Modifier)
}
