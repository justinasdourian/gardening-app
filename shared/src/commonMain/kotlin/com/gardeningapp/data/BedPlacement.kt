package com.gardeningapp.data

/**
 * Where a bed sits on the yard: the top-left corner of its footprint in feet, and how far it is turned.
 * [quarterTurns] counts clockwise 90° turns from the unrotated layout, 0 to 3.
 */
data class BedPlacement(val yardX: Int, val yardY: Int, val quarterTurns: Int = 0)
