package com.gardeningapp.ui.yard

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize

/**
 * Whether any part of a bed drawn at [bed], or of what hangs [margin] pixels around it such as its name tag,
 * falls inside a map of size [view].
 */
internal fun isInView(bed: IntRect, view: IntSize, margin: Int): Boolean = bed.left - margin < view.width &&
    bed.right + margin > 0 &&
    bed.top - margin < view.height &&
    bed.bottom + margin > 0
