package com.gardeningapp.data

/**
 * A count of days as packets print it: one number, where [min] equals [max], or a range such as 60 to 90.
 * Both are 1 to 365.
 */
data class DayRange(val min: Int, val max: Int = min) {
    init {
        require(min in DAYS && max in DAYS) { "Days must be in $DAYS" }
        require(min <= max) { "A range must run from low to high" }
    }

    /** "60" or "60–90", for the form and the screens. */
    fun format(): String = if (min == max) "$min" else "$min–$max"

    companion object {
        val DAYS = 1..365

        private val PATTERN = Regex("""\s*(\d{1,3})\s*(?:[-–]\s*(\d{1,3})\s*)?""")

        /** Reads "60", "65-75" or "65–75". Null for anything else, including a range that runs backwards. */
        fun parse(text: String): DayRange? {
            val match = PATTERN.matchEntire(text) ?: return null
            val min = match.groupValues[1].toInt()
            val max = match.groupValues[2].toIntOrNull() ?: min
            return if (min in DAYS && max in DAYS && min <= max) DayRange(min, max) else null
        }
    }
}
