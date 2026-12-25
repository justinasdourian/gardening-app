package com.gardeningapp.ui.harvests

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.HarvestCelebration

/**
 * One animation to play. [id] tells one from the next, and [bedId] and [area] say where the planting was when she
 * logged it, since clearing it takes it off the map.
 */
data class HarvestAnimation(val id: Long, val celebration: HarvestCelebration, val bedId: Long, val area: BedArea)
