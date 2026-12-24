package com.gardeningapp.data

import java.util.Random

/** How many harvests fill a basket. */
const val BASKET_SIZE = 10

private const val FIRST_POP_DIE = 10
private const val SECOND_POP_DIE = 11

/** What plays for a harvest, by its place among all the harvests she has logged. */
sealed interface HarvestPlay {
    /** The crop jumps into a basket, as harvest [number] (1 to [BASKET_SIZE]) of it. */
    data class Basket(val number: Int) : HarvestPlay

    /** The crop pops out of its bed, as pop [number] since the last full basket. */
    data class Pop(val number: Int) : HarvestPlay
}

/**
 * What plays at [place], 1 for her first harvest, on a phone with this [seed]. Ten harvests go into a basket, then
 * 1 to 20 pop, then a new basket starts. See `docs/decisions/harvests.md`.
 */
fun harvestPlayAt(place: Int, seed: Long): HarvestPlay {
    require(place >= 1) { "A harvest's place starts at 1, was $place" }
    val random = Random(seed)
    var left = place
    while (true) {
        if (left <= BASKET_SIZE) return HarvestPlay.Basket(left)
        left -= BASKET_SIZE
        // Like two dice: middle numbers come up most. Drawn once per basket, in basket order.
        val pops = 1 + random.nextInt(FIRST_POP_DIE) + random.nextInt(SECOND_POP_DIE)
        if (left <= pops) return HarvestPlay.Pop(left)
        left -= pops
    }
}
