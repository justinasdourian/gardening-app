package com.gardeningapp.data.scan

import androidx.compose.ui.graphics.ImageBitmap

/** A photo of one side of a packet, upright. It is only ever held in memory. */
expect class PacketPhoto {
    /** A copy for showing small, its longer side at most [longerSide] pixels. */
    fun thumbnail(longerSide: Int): ImageBitmap
}
