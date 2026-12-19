package com.gardeningapp.ui.yard

/** How many plantings of one bed are in the ground ([planted]) or planned for later ([planned]). */
data class BedCounts(val planted: Int, val planned: Int) {
    val total: Int get() = planted + planned

    val isEmpty: Boolean get() = total == 0
}
