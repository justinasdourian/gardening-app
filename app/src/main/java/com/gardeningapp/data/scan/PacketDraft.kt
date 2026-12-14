package com.gardeningapp.data.scan

/**
 * What could be read off a seed packet. Null means the field wasn't found. Ranges read "6-12", lengths
 * "1/2 in" or "8-12 ft".
 */
data class PacketDraft(
    val source: String? = null,
    val crop: String? = null,
    val variety: String? = null,
    val year: String? = null,
    val seedCount: String? = null,
    val netWeight: String? = null,
    val daysToMaturity: String? = null,
    val daysToEmerge: String? = null,
    val seedDepth: String? = null,
    val plantSpacing: String? = null,
    val rowSpacing: String? = null,
    val sun: String? = null,
)
