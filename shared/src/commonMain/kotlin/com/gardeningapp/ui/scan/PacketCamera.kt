package com.gardeningapp.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import com.gardeningapp.data.scan.PacketPhoto

/** The camera while it shows, which each phone does its own way. */
interface PacketCamera {
    var isFlashOn: Boolean

    /**
     * [onExposed] runs once the picture is being taken, with the frame on screen at that moment if the camera has
     * one. [onPhoto] then gets the upright photo, or null if it couldn't be taken. Both run on the main thread.
     */
    fun takePhoto(onExposed: (frame: ImageBitmap?) -> Unit, onPhoto: (PacketPhoto?) -> Unit)

    /** The live view. */
    @Composable
    fun Preview(modifier: Modifier)
}
