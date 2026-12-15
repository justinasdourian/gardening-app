package com.gardeningapp.data.scan

import com.gardeningapp.data.DayRange
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class PacketTextParserTest {
    private val parser = PacketTextParser(years = 1900..2027)

    @Test
    fun `reads names and dates off a front and back`() {
        val front = listOf(
            line("Beet", top = 100, height = 120),
            line("Golden", top = 260, height = 70),
            line("Lake Valley", top = 900),
            line("Net Wt 1 g", top = 1500),
        )
        val back = listOf(line("Packed for 2027 Sell by 12/27", top = 2000))

        val scanned = parser.parse(front, back)

        assertEquals("Lake Valley Organics", scanned.source)
        assertEquals("Beet", scanned.crop)
        assertEquals("Golden", scanned.variety)
        assertEquals(2027, scanned.year)
    }

    @Test
    fun `drops a speck read as a period in a variety name`() {
        val front = listOf(line("Sunflower", top = 100, height = 120), line("Mammoth. Russian", top = 260, height = 70))

        val scanned = parser.parse(front, emptyList())

        assertEquals("Mammoth Russian", scanned.variety)
    }

    @Test
    fun `reads labeled values on the same line and on the next`() {
        val back = listOf(
            line("Days to Emerge:", top = 100),
            line("6-12 Days", top = 150),
            line("Seed Depth: 1/2\" Seed Spacing: 1 seed every 4\"", top = 200),
            line("Row Spacing: 8' 12'", top = 250),
        )

        val scanned = parser.parse(emptyList(), back)

        assertEquals(DayRange(6, 12), scanned.daysToEmerge)
        assertEquals("1/2 in", scanned.plantingDepth)
        assertEquals("4 in", scanned.spacing)
        assertEquals("Row spacing: 8-12 ft", scanned.notes)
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

        val scanned = parser.parse(emptyList(), back)

        assertEquals("Row spacing: 8-10 in", scanned.notes)
        assertEquals("4-6 in", scanned.spacing)
    }

    @Test
    fun `reads a table set sideways`() {
        val back = listOf(
            OcrLine("Matures In", 80, 500, 140, 720, angle = -90f),
            OcrLine("60 days", 160, 545, 220, 695, angle = -90f),
        )

        val scanned = parser.parse(emptyList(), back)

        assertEquals(DayRange(60), scanned.daysToMaturity)
    }

    @Test
    fun `leaves a field empty when its text was not read`() {
        val scanned = parser.parse(listOf(line("BEET", top = 0)), listOf(line("Seed Depth:", top = 100)))

        assertNull(scanned.year)
        assertNull(scanned.plantingDepth)
    }

    @Test
    fun `drops a year no packet can have`() {
        val scanned = parser.parse(emptyList(), listOf(line("Packed for 2097", top = 0)))

        assertNull(scanned.year)
    }

    @Test
    fun `nothing readable gives an empty scan`() {
        val scanned = parser.parse(emptyList(), emptyList())

        assertTrue(scanned.isEmpty)
    }

    @Test
    fun `prefers the gardener's own crop and variety spellings`() {
        val own =
            PacketTextParser(1900..2027, knownCrops = listOf("Tomatillo Verde"), knownVarieties = listOf("Sungold"))

        val scanned = own.parse(listOf(line("TOMATILLO VERDE", top = 0), line("SUNGOLD", top = 200)), emptyList())

        assertEquals("Tomatillo Verde", scanned.crop)
        assertEquals("Sungold", scanned.variety)
    }

    private fun line(text: String, top: Int, left: Int = 0, height: Int = 40) =
        OcrLine(text, left, top, left + text.length * height / 2, top + height)
}
