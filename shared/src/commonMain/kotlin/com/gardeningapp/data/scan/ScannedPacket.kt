package com.gardeningapp.data.scan

import com.gardeningapp.data.DayRange

/** What could be read off a seed packet. Null means the field wasn't found; nothing here is a guess. */
data class ScannedPacket(
    val source: String? = null,
    val crop: String? = null,
    val variety: String? = null,
    val year: Int? = null,
    val seedCount: Int? = null,
    val daysToMaturity: DayRange? = null,
    val daysToEmerge: DayRange? = null,
    /** As printed, such as "1/4-1/2 in". */
    val plantingDepth: String? = null,
    /** Space between plants, as printed, such as "3 seeds every 4 in". */
    val spacing: String? = null,
    /** What the packet says that has no field of its own: row spacing and sun. */
    val notes: String? = null,
) {
    /** True when the scan found nothing at all, such as on a blurry photo. */
    val isEmpty: Boolean get() = this == ScannedPacket()
}
