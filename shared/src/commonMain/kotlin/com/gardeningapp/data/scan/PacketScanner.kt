package com.gardeningapp.data.scan

import android.graphics.Bitmap

private val SIDEWAYS = listOf(90, 270)

/** What was read on one side of a packet. [sidewaysYear] is a year only found with the photo turned. */
data class SideText(val lines: List<OcrLine>, val sidewaysYear: Int? = null)

/** Reads a packet's two sides and parses them together. */
class PacketScanner(private val reader: PacketReader, private val parser: PacketTextParser) {
    suspend fun readFront(photo: Bitmap): SideText = SideText(reader.read(photo, 0))

    /**
     * Packets print date stamps and side panels sideways, so when the back shows no year as it lies, it is read
     * again turned each way. Only the year is taken from those reads.
     */
    suspend fun readBack(photo: Bitmap): SideText {
        val lines = reader.read(photo, 0)
        if (parser.year(lines) != null) return SideText(lines)
        return SideText(lines, SIDEWAYS.firstNotNullOfOrNull { parser.year(reader.read(photo, it)) })
    }

    fun parse(front: SideText, back: SideText): ScannedPacket {
        val scanned = parser.parse(front.lines, back.lines)
        return if (scanned.year == null) scanned.copy(year = back.sidewaysYear) else scanned
    }
}
