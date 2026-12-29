package com.gardeningapp.data.scan

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale

actual class PacketPhoto(val bitmap: Bitmap) {
    actual fun thumbnail(longerSide: Int): ImageBitmap {
        val scale = longerSide.toFloat() / maxOf(bitmap.width, bitmap.height)
        if (scale >= 1f) return bitmap.asImageBitmap()
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return bitmap.scale(width, height).asImageBitmap()
    }
}
