package com.gardeningapp.data

/** What a packet says about growing its seed. A field the packet doesn't say is null. */
data class GrowingInfo(
    val daysToMaturity: DayRange? = null,
    val daysToEmerge: DayRange? = null,
    /** As printed, such as "1/4-1/2 in". At most [SeedRepository.MAX_GROWING_TEXT_LENGTH] characters. */
    val plantingDepth: String? = null,
    /** Space between plants, as printed. At most [SeedRepository.MAX_GROWING_TEXT_LENGTH] characters. */
    val spacing: String? = null,
) {
    val isEmpty: Boolean
        get() = daysToMaturity == null && daysToEmerge == null && plantingDepth == null && spacing == null
}
