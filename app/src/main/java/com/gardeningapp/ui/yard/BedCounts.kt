package com.gardeningapp.ui.yard

/** How many squares of one bed hold a crop in the ground ([planted]) or planned for later ([planned]). */
data class BedCounts(val planted: Int, val planned: Int) {
    val isEmpty: Boolean get() = planted + planned == 0
}
