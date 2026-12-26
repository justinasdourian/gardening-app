package com.gardeningapp.notifications

/** Kept taps in memory, which the tests keep from one app process to the next. */
internal class FakeKeptTaps : KeptTaps {
    private val taps = mutableListOf<Tap>()

    override fun add(tap: Tap) {
        taps += tap
    }

    override fun all(): List<Tap> = taps.toList()

    override fun remove(tap: Tap) {
        taps -= tap
    }
}
