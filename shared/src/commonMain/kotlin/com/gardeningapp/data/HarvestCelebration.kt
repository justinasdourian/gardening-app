package com.gardeningapp.data

/** A crop to draw, with the variety that picks its picture. */
data class CelebratedCrop(val cropName: String, val variety: String?)

/**
 * What to play for the newest harvest. [crops] are the ones to draw, oldest first and the new one last: every harvest
 * of the basket so far, or the new one alone for a pop.
 */
data class HarvestCelebration(val play: HarvestPlay, val crops: List<CelebratedCrop>)
