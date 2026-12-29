package com.gardeningapp.data.scan

/** Reads the text on a photo. */
fun interface PacketReader {
    /** The lines in [photo] as turned [degrees] clockwise (0, 90, 180 or 270), with boxes in the turned photo. */
    suspend fun read(photo: PacketPhoto, degrees: Int): List<OcrLine>
}
