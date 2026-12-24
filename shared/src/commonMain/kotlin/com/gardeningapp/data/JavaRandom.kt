package com.gardeningapp.data

private const val MULTIPLIER = 0x5DEECE66DL
private const val INCREMENT = 0xBL
private const val STATE_BITS = 48
private const val STATE_MASK = (1L shl STATE_BITS) - 1
private const val DRAW_BITS = 31

/**
 * The numbers `java.util.Random` gives for [seed], which iPhones don't have. Android phones already hold a seed, so
 * their run of pops must not change.
 */
internal class JavaRandom(seed: Long) {
    private var state = (seed xor MULTIPLIER) and STATE_MASK

    /** A number from 0 up to, but not including, [bound]. */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive, was $bound" }
        var bits = nextBits()
        val max = bound - 1
        if (bound and max == 0) return ((bound * bits.toLong()) shr DRAW_BITS).toInt()
        var value = bits % bound
        // Java draws again when the draw falls in the last, incomplete run of bound. The sum overflows there.
        while (bits - value + max < 0) {
            bits = nextBits()
            value = bits % bound
        }
        return value
    }

    private fun nextBits(): Int {
        state = (state * MULTIPLIER + INCREMENT) and STATE_MASK
        return (state ushr (STATE_BITS - DRAW_BITS)).toInt()
    }
}
