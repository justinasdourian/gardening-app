package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.Test

class HarvestPlayTest {
    @Test
    fun `the first 200 places play what the design's list says, for both seeds`() {
        val expected = javaClass.getResourceAsStream("/harvests/harvest-places.tsv")!!.bufferedReader().readLines()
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
    fun `there is no place before the first`() {
        assertFailsWith<IllegalArgumentException> { harvestPlayAt(0, 6) }
    }
}
