package com.gardeningapp.data.scan

import com.gardeningapp.data.DayRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun `takes the variety below a crop printed with a second name`() {
        val front = listOf(
            line("Arugula | Rocket", top = 100, height = 120),
            line("Astro", top = 260, height = 70),
        )

        val scanned = parser.parse(front, emptyList())

        assertEquals("Arugula", scanned.crop)
        assertEquals("Astro", scanned.variety)
    }

    @Test
    fun `does not take a misread second name for the variety`() {
        val front = listOf(
            line("MACHE | CORN SALAL", top = 100, height = 120),
            line("Big Seeded", top = 260, height = 70),
        )

        val scanned = parser.parse(front, emptyList())

        assertEquals("Big Seeded", scanned.variety)
    }

    @Test
    fun `reads a misread compound crop as the crop`() {
        val front = listOf(line("BEAN BUSHI", top = 100, height = 100), line("Provider", top = 210, height = 90))

        val scanned = parser.parse(front, emptyList())

        assertEquals("Bush Bean", scanned.crop)
        assertEquals("Provider", scanned.variety)
    }

    @Test
    fun `finds a crop only the description names`() {
        val front = listOf(line("SUNE", top = 100, height = 200), line("Mammoth Russian", top = 320, height = 90))
        val back = listOf(
            line("Mammoth Sunflower is an easy to grow summer annual", top = 100),
            line("and the state flower of Kansas. Stately sunflowers with", top = 150),
        )

        val scanned = parser.parse(front, back)

        assertEquals("Sunflower", scanned.crop)
        assertEquals("Mammoth Russian", scanned.variety)
    }

    @Test
    fun `leaves the crop empty when the description only mentions one in passing`() {
        val back = listOf(line("A good neighbor for your onion and leek beds this summer", top = 100))

        val scanned = parser.parse(emptyList(), back)

        assertNull(scanned.crop)
    }

    @Test
    fun `does not take digging advice for the planting depth`() {
        val back = listOf(
            line("Loosen the soil to a depth of 8\" to help the roots grow", top = 100),
            line("Seed Depth", top = 600),
            line("1/4\"", top = 660),
        )

        val scanned = parser.parse(emptyList(), back)

        assertEquals("¼ in", scanned.plantingDepth)
    }

    @Test
    fun `reads days to maturity printed over the word harvest`() {
        val front = listOf(line("40", top = 1000), line("Harvest", top = 1060))

        val scanned = parser.parse(front, emptyList())

        assertEquals(DayRange(40), scanned.daysToMaturity)
    }

    @Test
    fun `reads days to maturity that open a description`() {
        val back = listOf(line("80 days. A beloved spice pepper with deep roots", top = 100))

        val scanned = parser.parse(emptyList(), back)

        assertEquals(DayRange(80), scanned.daysToMaturity)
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
        assertEquals("½ in", scanned.plantingDepth)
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
            PacketTextParser(
                1900..2027,
                knownCrops = listOf("Tomatillo Verde"),
                knownVarieties = mapOf("tomatillo verde" to listOf("Sungold")),
            )

        val scanned = own.parse(listOf(line("TOMATILLO VERDE", top = 0), line("SUNGOLD", top = 200)), emptyList())

        assertEquals("Tomatillo Verde", scanned.crop)
        assertEquals("Sungold", scanned.variety)
    }

    @Test
    fun `does not take a short known variety from the description`() {
        val parser = PacketTextParser(1900..2027, knownVarieties = mapOf("tomato" to listOf("Red")))
        val front = listOf(line("Tomato", top = 100, height = 120), line("Brandywine", top = 260, height = 70))
        val back = listOf(line("Deep red fruit with rich flavor.", top = 100))

        val scanned = parser.parse(front, back)

        assertEquals("Brandywine", scanned.variety)
    }

    @Test
    fun `matches a known variety in whole words only`() {
        val parser = PacketTextParser(1900..2027, knownVarieties = mapOf("tomato" to listOf("Red")))
        val front = listOf(line("Tomato", top = 100, height = 120))
        val back = listOf(line("Sun required", top = 100))

        val scanned = parser.parse(front, back)

        assertNull(scanned.variety)
    }

    @Test
    fun `ignores a known variety of another crop`() {
        val parser = PacketTextParser(1900..2027, knownVarieties = mapOf("pepper" to listOf("Early Girl")))
        val front = listOf(line("Tomato", top = 100, height = 120), line("Early Girl Hybrid", top = 900))

        val scanned = parser.parse(front, emptyList())

        assertNull(scanned.variety)
    }

    @Test
    fun `keeps a longer name over a known variety that is one word of it`() {
        val parser = PacketTextParser(1900..2027, knownVarieties = mapOf("beet" to listOf("Gold")))
        val front = listOf(line("Beet", top = 100, height = 120), line("Touchstone Gold", top = 260, height = 70))

        val scanned = parser.parse(front, emptyList())

        assertEquals("Touchstone Gold", scanned.variety)
    }

    @Test
    fun `does not guess a companion plant named in the description`() {
        val front = listOf(line("SPARKY", top = 100, height = 200), line("French Dwarf", top = 320, height = 90))
        val back = listOf(
            line("Plant near tomatoes to deter pests.", top = 100),
            line("A friend to any tomato patch.", top = 150),
        )

        val scanned = parser.parse(front, back)

        assertNull(scanned.crop)
    }

    @Test
    fun `takes the crop from a title on the back`() {
        val back = bodyLines() + line("Cherokee Purple Tomato", top = 0, height = 80)

        val scanned = parser.parse(emptyList(), back)

        assertEquals("Tomato", scanned.crop)
    }

    @Test
    fun `takes a crop name printed alone in capitals on the back at any size`() {
        val back = bodyLines() + line("ZINNIA", top = 0, height = 36)

        val scanned = parser.parse(emptyList(), back)

        assertEquals("Zinnia", scanned.crop)
    }

    @Test
    fun `does not take a labeled list on the back for the title`() {
        val back = bodyLines() + line("Companions: Tomatoes, Basil", top = 0, height = 80) +
            line("COMPANION PLANTS: TOMATOES", top = 90, height = 80)

        val scanned = parser.parse(emptyList(), back)

        assertNull(scanned.crop)
    }

    @Test
    fun `does not take a back line set like the description for the title`() {
        val back = bodyLines() + line("Good With Tomatoes", top = 0)

        val scanned = parser.parse(emptyList(), back)

        assertNull(scanned.crop)
    }

    @Test
    fun `offers the varieties of a crop saved as a plural`() {
        val own = PacketTextParser(
            1900..2027,
            knownCrops = listOf("Tomatoes"),
            knownVarieties = mapOf("tomatoes" to listOf("Sungold")),
        )
        val front = listOf(line("TOMATO", top = 0, height = 120), line("Sungold", top = 900))

        val scanned = own.parse(front, emptyList())

        assertEquals("Tomatoes", scanned.crop)
        assertEquals("Sungold", scanned.variety)
    }

    @Test
    fun `files a crop under the gardener's singular or unspaced name`() {
        val own = PacketTextParser(1900..2027, knownCrops = listOf("Strawberries", "Bokchoy"))

        val strawberry = own.parse(listOf(line("Strawberry", top = 0)), emptyList())
        val bokChoy = own.parse(listOf(line("Bok Choy", top = 0)), emptyList())

        assertEquals("Strawberries", strawberry.crop)
        assertEquals("Bokchoy", bokChoy.crop)
    }

    @Test
    fun `does not take germination days that open a line for days to maturity`() {
        val back = listOf(
            line("Seedlings germinate in", top = 100),
            line("10-14 days. Keep soil moist.", top = 150),
        )

        val scanned = parser.parse(emptyList(), back)

        assertNull(scanned.daysToMaturity)
    }

    @Test
    fun `writes a scanned fraction as one character`() {
        val depth = listOf(line("Seed Depth: 1/4-1/2\"", top = 100))
        val spacing = listOf(line("Spacing: 1 1/2\"", top = 100))

        val scannedDepth = parser.parse(emptyList(), depth).plantingDepth
        val scannedSpacing = parser.parse(emptyList(), spacing).spacing

        assertEquals("¼-½ in", scannedDepth)
        assertEquals("1½ in", scannedSpacing)
    }

    private fun bodyLines() = listOf(
        line("A sweet and reliable choice for the home garden.", top = 200),
        line("Sow after the last frost in rich soil.", top = 250),
        line("Water deeply once a week through summer.", top = 300),
    )

    private fun line(text: String, top: Int, left: Int = 0, height: Int = 40) =
        OcrLine(text, left, top, left + text.length * height / 2, top + height)
}
