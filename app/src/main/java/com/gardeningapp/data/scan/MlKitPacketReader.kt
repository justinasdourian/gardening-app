package com.gardeningapp.data.scan

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** ML Kit's on-device Latin text recognition. The only code that touches ML Kit. */
class MlKitPacketReader : PacketReader {
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun read(photo: Bitmap, degrees: Int): List<OcrLine> = suspendCancellableCoroutine { result ->
        recognizer.process(InputImage.fromBitmap(photo, degrees))
            .addOnSuccessListener { result.resume(it.lines().also(::logForDiagnosis)) }
            .addOnFailureListener { result.resumeWithException(it) }
    }

    private fun Text.lines(): List<OcrLine> = textBlocks.flatMap { it.lines }.mapNotNull { line ->
        val box = line.boundingBox ?: return@mapNotNull null
        OcrLine(line.text, box.left, box.top, box.right, box.bottom, line.angle)
    }

    /**
     * Off unless a developer turns it on over adb (`setprop log.tag.PacketScan DEBUG`), to turn a misread
     * packet into a test fixture. The format is the fixtures' own.
     */
    private fun logForDiagnosis(lines: List<OcrLine>) {
        if (!Log.isLoggable(LOG_TAG, Log.DEBUG)) return
        Log.d(LOG_TAG, "read ${lines.size} lines")
        lines.forEach {
            Log.d(LOG_TAG, "[\"${it.text}\", ${it.left}, ${it.top}, ${it.right}, ${it.bottom}, ${it.angle}]")
        }
    }

    private companion object {
        const val LOG_TAG = "PacketScan"
    }
}
