package com.gardeningapp.ui.scan

import androidx.compose.runtime.Composable

/** This phone's camera and the permission to use it. */
interface PhoneCamera {
    /** Scanning isn't offered without one. */
    val exists: Boolean

    /** [onAnswer] hears what the gardener said to [CameraPermission.ask]. */
    @Composable
    fun rememberPermission(onAnswer: (Boolean) -> Unit): CameraPermission

    /** The camera, on for as long as this is composed. */
    @Composable
    fun rememberCamera(): PacketCamera
}
