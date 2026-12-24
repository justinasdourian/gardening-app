package com.gardeningapp.proof

/** [count] with the phone's thousands separator, because shared strings have no `%,d`. */
expect fun formatCount(count: Int): String
