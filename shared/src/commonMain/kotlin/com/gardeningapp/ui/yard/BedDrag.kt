package com.gardeningapp.ui.yard

import com.gardeningapp.data.BedPlacement

/** A bed being dragged: where it would land, and whether it can, which is false when it would overlap another. */
data class BedDrag(val placement: BedPlacement, val isValid: Boolean)
