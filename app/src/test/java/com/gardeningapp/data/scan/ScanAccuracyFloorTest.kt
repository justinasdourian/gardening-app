package com.gardeningapp.data.scan

import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Scores every field over the spike packets and fails if one drops below its count here, so a parser change
 * can't quietly make a field worse. Raise a count when the parser gets better. The parser was tuned on these
 * packets, so the counts guard against regressions; they don't measure accuracy on new packets.
 */
@RunWith(RobolectricTestRunner::class)
class ScanAccuracyFloorTest {
    private val floor = mapOf(
        "source" to 22,
        "crop" to 23,
        "variety" to 22,
        "year" to 16,
        "seedCount" to 2,
        "daysToMaturity" to 20,
        "daysToEmerge" to 20,
        "plantingDepth" to 20,
        "spacing" to 20,
    )

    @Test
    fun `no field reads fewer spike packets than before`() {
        val parser = PacketTextParser(years = 1900..2027)

        val read = scanFixtures().map { it to parser.parse(it.front, it.back).asText() }

        val scores = floor.keys.associateWith { field ->
            val printed = read.filter { (fixture, _) -> field in fixture.expected }
            val correct = printed.count { (fixture, scanned) ->
                scanned[field].orEmpty().equals(fixture.expected[field], ignoreCase = true)
            }
            correct to printed.size
        }
        val report = scores.entries.joinToString { (field, score) -> "$field ${score.first}/${score.second}" }
        println(report)
        assertTrue(floor.all { (field, least) -> scores.getValue(field).first >= least }, report)
    }

    private fun ScannedPacket.asText(): Map<String, String?> = mapOf(
        "source" to source,
        "crop" to crop,
        "variety" to variety,
        "year" to year?.toString(),
        "seedCount" to seedCount?.toString(),
        "daysToMaturity" to daysToMaturity?.let { asRange(it.min, it.max) },
        "daysToEmerge" to daysToEmerge?.let { asRange(it.min, it.max) },
        "plantingDepth" to plantingDepth,
        "spacing" to spacing,
    )

    private fun asRange(min: Int, max: Int): String = if (min == max) "$min" else "$min-$max"
}
