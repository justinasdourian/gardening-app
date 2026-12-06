package com.gardeningapp.ui.yard

/** How many squares of one bed hold a crop in the ground ([planted]) or planned for later ([planned]). */
data class BedCounts(val planted: Int, val planned: Int) {
    val total: Int get() = planted + planned

    val isEmpty: Boolean get() = total == 0
}
