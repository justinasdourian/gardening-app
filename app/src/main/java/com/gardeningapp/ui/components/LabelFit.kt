package com.gardeningapp.ui.components

/** What a planting's label says, from most to least. */
enum class LabelChoice { CropAndVariety, CropOnly, None }

/** Picks the longest label that fits an area. Widths are measured with the real text at the phone's font size. */
object LabelFit {
    /**
     * The longest label that fits an area [areaWidth] by [areaHeight] pixels once [padding] is kept clear on every
     * side: "Crop Variety" ([fullWidth] wide), else the crop alone ([cropWidth]), else none. [lineHeight] is the
     * height of one line of text.
     */
    fun choose(
        areaWidth: Float,
        areaHeight: Float,
        padding: Float,
        lineHeight: Float,
        fullWidth: Float,
        cropWidth: Float,
    ): LabelChoice {
        val room = areaWidth - 2 * padding
        return when {
            areaHeight < lineHeight + 2 * padding -> LabelChoice.None
            fullWidth <= room -> LabelChoice.CropAndVariety
            cropWidth <= room -> LabelChoice.CropOnly
            else -> LabelChoice.None
        }
    }
}
