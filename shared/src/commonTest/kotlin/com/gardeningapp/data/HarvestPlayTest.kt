package com.gardeningapp.data

import com.gardeningapp.testFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HarvestPlayTest {
    @Test
    fun `the first 200 places play what the design's list says for both seeds`() {
        val expected = testFile("harvests/harvest-places.tsv").lines()
            .drop(1)
            .filter { it.isNotBlank() }
            .map { it.trim().split('\t') }

        val actual = expected.map { (seed, place) ->
            val play = harvestPlayAt(place.toInt(), seed.toLong())
            val (kind, number) = when (play) {
                is HarvestPlay.Basket -> "basket" to play.number
                is HarvestPlay.Pop -> "pop" to play.number
            }
            listOf(seed, place, kind, number.toString())
        }

        assertEquals(400, expected.size)
        assertEquals(expected, actual)
    }

    @Test
    fun `seeds of any size and sign pop as Java's random numbers say`() {
        val expected = mapOf(
            -1L to listOf(11, 15, 6, 9, 6, 9, 9, 3),
            Long.MIN_VALUE to listOf(7, 15, 8, 8, 10, 10, 9, 7),
            Long.MAX_VALUE to listOf(11, 15, 6, 9, 6, 9, 9, 3),
            -6148914691236517206L to listOf(15, 12, 9, 6, 8, 8, 7, 15),
        )

        val actual = expected.mapValues { (seed, _) -> popsAfterBaskets(seed) }

        assertEquals(expected, actual)
    }

    @Test
    fun `there is no place before the first`() {
        assertFailsWith<IllegalArgumentException> { harvestPlayAt(0, 6) }
    }

    /** How many harvests pop after each of the first eight baskets. */
    private fun popsAfterBaskets(seed: Long): List<Int> {
        var place = 1
        return List(8) {
            place += BASKET_SIZE
            val first = place
            while (harvestPlayAt(place, seed) is HarvestPlay.Pop) place++
            place - first
        }
    }
}
