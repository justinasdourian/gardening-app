package com.gardeningapp.ui.yard

/**
 * Where the system covers the map, in pixels: the status bar at the [top] while there is no header, and the home
 * indicator or navigation bar at the [bottom] while there is no tab bar.
 */
data class MapRoom(val top: Float = 0f, val bottom: Float = 0f)
