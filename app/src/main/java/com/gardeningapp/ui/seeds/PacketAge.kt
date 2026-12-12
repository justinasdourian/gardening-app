package com.gardeningapp.ui.seeds

/** A packet's year and how many whole years ago that was. */
data class PacketAge(val year: Int, val yearsOld: Int) {
    val isThisYear: Boolean get() = yearsOld == 0
}

/** The age of a packet packed for [year], or null with no year. A year in the future counts as this year. */
fun packetAge(year: Int?, currentYear: Int): PacketAge? =
    year?.let { PacketAge(it, (currentYear - it).coerceAtLeast(0)) }
