package com.gardeningapp.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ByteLruCacheTest {
    // Room for ten bytes, where each value is as big as its text is long.
    private val cache = ByteLruCache<Int, String>(maxBytes = 10) { it.length }

    @Test
    fun `it drops the oldest values to stay under its limit`() {
        cache.put(1, "aaaa")
        cache.put(2, "bbbb")

        cache.put(3, "cccccc")

        assertNull(cache[1])
        assertEquals("bbbb", cache[2])
        assertEquals("cccccc", cache[3])
    }

    @Test
    fun `a value used recently is kept`() {
        cache.put(1, "aaaa")
        cache.put(2, "bbbb")
        cache[1]

        cache.put(3, "cccc")

        assertEquals("aaaa", cache[1])
        assertNull(cache[2])
    }

    @Test
    fun `replacing a value counts only the new one`() {
        cache.put(1, "aaaaaaaa")
        cache.put(1, "aaaa")

        cache.put(2, "bbbbbb")

        assertEquals("aaaa", cache[1])
        assertEquals("bbbbbb", cache[2])
    }

    @Test
    fun `a value bigger than the limit is not kept`() {
        cache.put(1, "aaaaaaaaaaaa")

        assertNull(cache[1])
    }
}
