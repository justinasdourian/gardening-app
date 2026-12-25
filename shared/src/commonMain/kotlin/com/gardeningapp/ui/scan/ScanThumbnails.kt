package com.gardeningapp.ui.scan

import androidx.compose.ui.graphics.ImageBitmap

/** The photos of a packet, for showing small. */
data class ScanThumbnails(val front: ImageBitmap? = null, val back: ImageBitmap? = null) {
    fun with(side: PacketSide, photo: ImageBitmap?): ScanThumbnails = when (side) {
        PacketSide.Front -> copy(front = photo)
        PacketSide.Back -> copy(back = photo)
    }
}
