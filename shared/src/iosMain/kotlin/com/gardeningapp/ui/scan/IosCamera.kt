package com.gardeningapp.ui.scan

import platform.UIKit.UIImage
import platform.UIKit.UIView

/** One opening of an iPhone camera. The debug app's sample camera is written in Swift, hence the plain types. */
interface IosCamera {
    /** Shows what the camera sees. */
    val view: UIView

    fun start()

    fun stop()

    fun setFlash(isOn: Boolean)

    /**
     * [onExposed] runs as the picture is taken, with the frame on screen if there is one. [onPhoto] gets the
     * upright picture, or null if it couldn't be taken. Both must run on the main thread.
     */
    fun takePhoto(onExposed: (UIImage?) -> Unit, onPhoto: (UIImage?) -> Unit)
}
