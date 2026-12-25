@file:OptIn(ExperimentalForeignApi::class)

package com.gardeningapp

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.useContents
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.Foundation.NSError
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.writeToFile
import platform.ImageIO.kCGImagePropertyOrientationUp
import platform.UIKit.UIImage
import platform.Vision.VNImageRequestHandler
import platform.Vision.VNRecognizeTextRequest
import platform.Vision.VNRecognizedText
import platform.Vision.VNRecognizedTextObservation
import platform.Vision.VNRequestTextRecognitionLevelAccurate

/** Throwaway: writes what Apple's reader sees on the sample packet, to learn whether it runs on a simulator. */
@OptIn(BetaInteropApi::class)
fun spikeReadSamples(folder: String, output: String) {
    MainScope().launch(Dispatchers.IO) {
        val report = StringBuilder()
        for (side in listOf("front", "back")) {
            for (correction in listOf(true, false)) {
                report.appendLine("== $side correction=$correction")
                try {
                    report.append(read("$folder/sample-packet-$side.png", correction))
                } catch (e: Throwable) {
                    report.appendLine("FAILED: ${e.message}")
                }
                write(report.toString(), output)
            }
        }
        report.appendLine("DONE")
        write(report.toString(), output)
    }
}

@Suppress("CAST_NEVER_SUCCEEDS") // Kotlin and Foundation strings bridge.
@OptIn(BetaInteropApi::class)
private fun write(text: String, path: String) {
    (text as NSString).writeToFile(path, true, NSUTF8StringEncoding, null)
}

@OptIn(BetaInteropApi::class)
private fun read(path: String, correction: Boolean): String {
    val image = requireNotNull(UIImage.imageWithContentsOfFile(path)) { "No picture" }
    val request = VNRecognizeTextRequest()
    request.recognitionLevel = VNRequestTextRecognitionLevelAccurate
    request.recognitionLanguages = listOf("en-US")
    request.usesLanguageCorrection = correction
    val handler = VNImageRequestHandler(
        requireNotNull(image.CGImage) { "No bitmap" },
        kCGImagePropertyOrientationUp,
        emptyMap<Any?, Any>(),
    )
    memScoped {
        val error = alloc<ObjCObjectVar<NSError?>>()
        check(handler.performRequests(listOf(request), error.ptr)) { "${error.value?.localizedDescription}" }
    }
    val report = StringBuilder()
    request.results.orEmpty().filterIsInstance<VNRecognizedTextObservation>().forEach { found ->
        val text = found.topCandidates(1u).filterIsInstance<VNRecognizedText>().firstOrNull()?.string
        val left = found.topLeft.useContents { "$x,$y" }
        val right = found.topRight.useContents { "$x,$y" }
        report.appendLine("$text | $left | $right")
    }
    return report.toString()
}
