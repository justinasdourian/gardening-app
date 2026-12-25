package com.gardeningapp.ui.components

/** How a planting's label is set, from most to least. */
sealed interface LabelLayout {
    /** No room for even the crop. */
    data object None : LabelLayout

    /** Crop, then [variety] on the same line when there is one. */
    data class OneLine(val variety: String?) : LabelLayout

    /** The crop, with [variety] under it. */
    data class Stacked(val variety: String) : LabelLayout
}

/** Picks the label that fits an area. Widths are measured with the real text at the phone's font size. */
object LabelFit {
    private const val ELLIPSIS = "…"

    /** The fewest letters of a cut variety worth showing. */
    private const val MIN_VARIETY_LETTERS = 3

    /**
     * The label for an area [areaWidth] by [areaHeight] pixels with [padding] kept clear at the sides. Above and below,
     * a short area gives up the padding before it gives up the label. The crop ([cropWidth]) is never cut, so without
     * room for it there is no label. Then "Crop Variety" on one line; else the
     * crop over the variety when there is room for two lines and [stackRoom]; else one line with the variety cut to
     * fit. A variety that can't keep three letters is left out. [joinedWidth] measures the one-line label,
     * [varietyWidth] the variety alone. [markWidth] is kept free at the end of the first line when the crop leaves room
     * for it, such as for the harvest basket.
     */
    fun choose(
        areaWidth: Float,
        areaHeight: Float,
        padding: Float,
        lineHeight: Float,
        stackRoom: Float,
        cropWidth: Float,
        variety: String?,
        joinedWidth: (variety: String) -> Float,
        varietyWidth: (variety: String) -> Float,
        markWidth: Float = 0f,
    ): LabelLayout {
        val room = areaWidth - 2 * padding
        if (areaHeight < lineHeight || cropWidth > room) return LabelLayout.None
        if (variety == null) return LabelLayout.OneLine(null)
        val firstLineRoom = if (cropWidth + markWidth <= room) room - markWidth else room
        if (joinedWidth(variety) <= firstLineRoom) return LabelLayout.OneLine(variety)
        if (areaHeight >= 2 * lineHeight + stackRoom) {
            val under = cut(variety) { varietyWidth(it) <= room }
            return if (under == null) LabelLayout.OneLine(null) else LabelLayout.Stacked(under)
        }
        return LabelLayout.OneLine(cut(variety) { joinedWidth(it) <= firstLineRoom })
    }

    /** [text] if it fits, else its longest prefix that fits with "…", or null if that would keep under three letters. */
    private fun cut(text: String, fits: (String) -> Boolean): String? {
        if (fits(text)) return text
        for (length in text.length - 1 downTo MIN_VARIETY_LETTERS) {
            val prefix = text.take(length).trimEnd()
            if (prefix.length >= MIN_VARIETY_LETTERS && fits(prefix + ELLIPSIS)) return prefix + ELLIPSIS
        }
        return null
    }
}
