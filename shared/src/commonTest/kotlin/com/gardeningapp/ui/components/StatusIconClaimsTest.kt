package com.gardeningapp.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class StatusIconClaimsTest {
    private var areWhite = false
    private val claims = StatusIconClaims { areWhite = it }
    private val map = Any()
    private val notes = Any()

    @Test
    fun `notes over the map are dark and closing them brings white back`() {
        claims.claim(map, isWhite = true)
        assertEquals(true, areWhite)

        claims.claim(notes, isWhite = false)
        assertEquals(false, areWhite)

        claims.release(notes)
        assertEquals(true, areWhite)
    }

    @Test
    fun `editing a bed turns the map's icons dark until Done`() {
        claims.claim(map, isWhite = true)

        claims.claim(map, isWhite = false)
        assertEquals(false, areWhite)

        claims.claim(map, isWhite = true)
        assertEquals(true, areWhite)
    }

    @Test
    fun `a screen that changes its color stays under the newer one`() {
        claims.claim(map, isWhite = true)
        claims.claim(notes, isWhite = false)

        claims.claim(map, isWhite = true)

        assertEquals(false, areWhite)
    }

    @Test
    fun `the icons are dark once nothing claims them`() {
        claims.claim(map, isWhite = true)

        claims.release(map)

        assertEquals(false, areWhite)
    }

    @Test
    fun `a cover keeps the icons dark whatever is claimed under it`() {
        claims.cover()

        claims.claim(map, isWhite = true)
        assertEquals(false, areWhite)

        claims.uncover()
        assertEquals(true, areWhite)
    }
}
