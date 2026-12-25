package com.gardeningapp.ui.history

/** The plantings that went in during [year]. */
data class HistoryYear(val year: Int, val items: List<HistoryItem>)
