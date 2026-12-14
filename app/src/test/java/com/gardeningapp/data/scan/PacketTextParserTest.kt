package com.gardeningapp.data.scan

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class PacketTextParserTest {
    @Test
    fun `reads names, dates and weight off a front and back`() {
        val front = listOf(
            line("Beet", top = 100, height = 120),
            line("Golden", top = 260, height = 70),
            line("Lake Valley", top = 900),
            line("Net Wt 1 g", top = 1500),
        )
        val back = listOf(line("Packed for 2027 Sell by 12/27", top = 2000))

        val draft = PacketTextParser().parse(front, back)

        assertEquals("Lake Valley Organics", draft.source)
        assertEquals("Beet", draft.crop)
        assertEquals("Golden", draft.variety)
        assertEquals("2027", draft.year)
        assertEquals("1 g", draft.netWeight)
    }

    @Test
    fun `reads labeled values on the same line and on the next`() {
        val back = listOf(
            line("Days to Emerge:", top = 100),
            line("6-12 Days", top = 150),
            line("Seed Depth: 1/2\" Seed Spacing: 1 seed every 4\"", top = 200),
            line("Row Spacing: 8' 12'", top = 250),
        )

        val draft = PacketTextParser().parse(emptyList(), back)

        assertEquals("6-12", draft.daysToEmerge)
        assertEquals("1/2 in", draft.seedDepth)
        assertEquals("4 in", draft.plantSpacing)
        assertEquals("8-12 ft", draft.rowSpacing)
    }

    @Test
    fun `reads a table whose labels wrap onto two rows`() {
        val back = listOf(
            line("Row", left = 0, top = 100),
            line("Spacing", left = 0, top = 145),
            line("Plant", left = 300, top = 100),
            line("Spacing", left = 300, top = 145),
            line("8-10 in.", left = 0, top = 210),
            line("4-6 in.", left = 300, top = 210),
        )

        val draft = PacketTextParser().parse(emptyList(), back)

        assertEquals("8-10 in", draft.rowSpacing)
        assertEquals("4-6 in", draft.plantSpacing)
    }

    @Test
    fun `reads a table set sideways`() {
        val back = listOf(
            OcrLine("Matures In", 80, 500, 140, 720, angle = -90f),
            OcrLine("60 days", 160, 545, 220, 695, angle = -90f),
        )

        val draft = PacketTextParser().parse(emptyList(), back)

        assertEquals("60", draft.daysToMaturity)
    }

    @Test
    fun `leaves a field empty when its text was not read`() {
        val draft = PacketTextParser().parse(listOf(line("BEET", top = 0)), listOf(line("Seed Depth:", top = 100)))

        assertNull(draft.year)
        assertNull(draft.seedDepth)
    }

    private fun line(text: String, top: Int, left: Int = 0, height: Int = 40) =
        OcrLine(text, left, top, left + text.length * height / 2, top + height)
}
