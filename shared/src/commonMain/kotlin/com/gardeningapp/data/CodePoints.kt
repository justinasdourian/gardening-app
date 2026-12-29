package com.gardeningapp.data

/** How many Unicode code points are in this text. An emoji is one, though it takes two chars. */
internal fun String.codePointLength(): Int = indices.count { !isSecondOfPair(it) }

/** The first [count] code points, never splitting a surrogate pair. */
internal fun String.takeCodePoints(count: Int): String {
    val end = indices.asSequence().filterNot { isSecondOfPair(it) }.elementAtOrNull(count) ?: length
    return substring(0, end)
}

private fun String.isSecondOfPair(index: Int): Boolean =
    index > 0 && this[index].isLowSurrogate() && this[index - 1].isHighSurrogate()
