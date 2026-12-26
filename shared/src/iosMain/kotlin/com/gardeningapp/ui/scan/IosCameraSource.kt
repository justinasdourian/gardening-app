package com.gardeningapp.ui.scan

/** Where an iPhone's pictures come from, and whether they may be taken. */
interface IosCameraSource {
    val hasCamera: Boolean

    val isAllowed: Boolean

    /** [onAnswer] must run on the main thread. */
    fun ask(onAnswer: (Boolean) -> Unit)

    fun openCamera(): IosCamera
}
