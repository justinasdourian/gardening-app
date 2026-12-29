@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package com.gardeningapp.data.scan

import kotlin.math.roundToInt
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.useContents
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import platform.CoreGraphics.CGPoint
import platform.Foundation.NSError
import platform.ImageIO.kCGImagePropertyOrientationDown
import platform.ImageIO.kCGImagePropertyOrientationLeft
import platform.ImageIO.kCGImagePropertyOrientationRight
import platform.ImageIO.kCGImagePropertyOrientationUp
import platform.Vision.VNImageRequestHandler
import platform.Vision.VNRecognizeTextRequest
import platform.Vision.VNRecognizedText
import platform.Vision.VNRecognizedTextObservation
import platform.Vision.VNRequestTextRecognitionLevelAccurate

/** Apple's on-device text recognition. The only code that touches Vision. */
class ApplePacketReader : PacketReader {
    // Reads that run together have been reported to hang.
    private val oneAtATime = Mutex()

    override suspend fun read(photo: PacketPhoto, degrees: Int): List<OcrLine> = oneAtATime.withLock {
        withContext(Dispatchers.IO) { recognize(photo, degrees) }
    }

    private fun recognize(photo: PacketPhoto, degrees: Int): List<OcrLine> {
        val (width, height) = photo.image.size.useContents {
            (width * photo.image.scale).roundToInt() to (height * photo.image.scale).roundToInt()
        }
        val request = VNRecognizeTextRequest()
        request.recognitionLevel = VNRequestTextRecognitionLevelAccurate
        request.recognitionLanguages = listOf("en-US")
        val handler = VNImageRequestHandler(
            requireNotNull(photo.image.CGImage) { "The photo has no pixels" },
            orientation(degrees),
            emptyMap<Any?, Any>(),
        )
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            check(handler.performRequests(listOf(request), error.ptr)) { "${error.value?.localizedDescription}" }
        }
        return request.results.orEmpty().filterIsInstance<VNRecognizedTextObservation>().mapNotNull { found ->
            val best = found.topCandidates(1u).filterIsInstance<VNRecognizedText>().firstOrNull()
                ?: return@mapNotNull null
            val corners = UnitQuad(
                found.topLeft.toUnitPoint(),
                found.topRight.toUnitPoint(),
                found.bottomRight.toUnitPoint(),
                found.bottomLeft.toUnitPoint(),
            )
            visionLine(best.string, corners, width, height, degrees)
        }
    }

    private fun orientation(degrees: Int) = when (degrees) {
        90 -> kCGImagePropertyOrientationRight
        180 -> kCGImagePropertyOrientationDown
        270 -> kCGImagePropertyOrientationLeft
        else -> kCGImagePropertyOrientationUp
    }

    private fun CValue<CGPoint>.toUnitPoint() = useContents { UnitPoint(x, y) }
}
