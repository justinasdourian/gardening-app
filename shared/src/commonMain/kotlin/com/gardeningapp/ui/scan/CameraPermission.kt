package com.gardeningapp.ui.scan

/** Whether the gardener lets the app use the camera. */
interface CameraPermission {
    val isAllowed: Boolean

    /** Shows the phone's own question. The answer goes to whoever made this. */
    fun ask()

    /** The app's page in the phone's Settings, where a "no" can be changed. */
    fun openSettings()
}
