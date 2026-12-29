@file:OptIn(ExperimentalForeignApi::class)

package com.gardeningapp.data.scan

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlin.math.roundToInt
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.posix.memcpy

private const val THUMBNAIL_QUALITY = 0.9

actual class PacketPhoto(val image: UIImage) {
    actual fun thumbnail(longerSide: Int): ImageBitmap {
        val (width, height) = image.size.useContents { width * image.scale to height * image.scale }
        val scale = minOf(1.0, longerSide / maxOf(width, height))
        val small = image.redrawn(
            (width * scale).roundToInt().coerceAtLeast(1),
            (height * scale).roundToInt().coerceAtLeast(1),
        )
        val data = requireNotNull(UIImageJPEGRepresentation(small, THUMBNAIL_QUALITY)) { "Couldn't encode" }
        val bytes = ByteArray(data.length.toInt())
        bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
        return Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }
}

/** This picture drawn upright at [width] by [height] pixels. */
internal fun UIImage.redrawn(width: Int, height: Int): UIImage {
    val format = UIGraphicsImageRendererFormat()
    format.scale = 1.0
    val size = CGSizeMake(width.toDouble(), height.toDouble())
    return UIGraphicsImageRenderer(size = size, format = format).imageWithActions {
        drawInRect(CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()))
    }
}
