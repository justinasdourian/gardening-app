package com.gardeningapp.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class LabelFitTest {
    /** Every letter is 10 wide, and the crop is "Bean" at 40. */
    private fun choose(areaWidth: Float, areaHeight: Float = 60f, variety: String? = "Provider") = LabelFit.choose(
        areaWidth = areaWidth,
        areaHeight = areaHeight,
        padding = 4f,
        lineHeight = 14f,
        stackRoom = 16f,
        cropWidth = 40f,
        variety = variety,
        joinedWidth = { 40f + 10f + it.length * 10f },
        varietyWidth = { it.length * 10f },
    )

    @Test
    fun `a wide area shows the crop and variety on one line`() {
        assertEquals(LabelLayout.OneLine("Provider"), choose(areaWidth = 138f))
    }

    @Test
    fun `a narrower tall area stacks the variety under the crop`() {
        assertEquals(LabelLayout.Stacked("Provider"), choose(areaWidth = 137f))
        assertEquals(LabelLayout.Stacked("Provi…"), choose(areaWidth = 68f))
    }

    @Test
    fun `a narrower short area cuts the variety on the one line`() {
        assertEquals(LabelLayout.OneLine("Prov…"), choose(areaWidth = 108f, areaHeight = 40f))
    }

    @Test
    fun `a variety that can't keep three letters is left out`() {
        assertEquals(LabelLayout.OneLine(null), choose(areaWidth = 80f, areaHeight = 40f))
        assertEquals(LabelLayout.OneLine(null), choose(areaWidth = 48f, areaHeight = 40f))
    }

    @Test
    fun `a planting with no variety shows the crop`() {
        assertEquals(LabelLayout.OneLine(null), choose(areaWidth = 200f, variety = null))
    }

    @Test
    fun `an area too narrow for the crop shows no label`() {
        assertEquals(LabelLayout.None, choose(areaWidth = 47f))
    }

    @Test
    fun `a short area gives up the padding above and below before the label`() {
        assertEquals(LabelLayout.OneLine("Provider"), choose(areaWidth = 400f, areaHeight = 14f))
    }

    @Test
    fun `an area too short for a line of text shows no label`() {
        assertEquals(LabelLayout.None, choose(areaWidth = 400f, areaHeight = 13f))
    }

    @Test
    fun `the basket takes room from the variety on the first line but never from the crop`() {
        fun chooseMarked(areaWidth: Float, areaHeight: Float = 60f) = LabelFit.choose(
            areaWidth = areaWidth,
            areaHeight = areaHeight,
            padding = 4f,
            lineHeight = 14f,
            stackRoom = 16f,
            cropWidth = 40f,
            variety = "Provider",
            joinedWidth = { 40f + 10f + it.length * 10f },
            varietyWidth = { it.length * 10f },
            markWidth = 10f,
        )

        assertEquals(LabelLayout.OneLine("Provider"), chooseMarked(areaWidth = 148f))
        assertEquals(LabelLayout.Stacked("Provider"), chooseMarked(areaWidth = 147f))
        assertEquals(LabelLayout.OneLine(null), chooseMarked(areaWidth = 48f, areaHeight = 40f))
    }
}
