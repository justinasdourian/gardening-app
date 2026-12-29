package com.gardeningapp.ui.app

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SplashHoldTest {
    @Test
    fun `the splash stays up until the yard has loaded`() {
        assertFalse(
            isSplashDone(isRecreation = false, isYardLoaded = false, elapsedMillis = 5_000, isReducedMotion = false),
        )
        assertFalse(
            isSplashDone(isRecreation = false, isYardLoaded = false, elapsedMillis = 5_000, isReducedMotion = true),
        )
    }

    @Test
    fun `a fast load still waits for the icon's pop to finish`() {
        assertFalse(
            isSplashDone(isRecreation = false, isYardLoaded = true, elapsedMillis = 699, isReducedMotion = false),
        )

        assertTrue(
            isSplashDone(isRecreation = false, isYardLoaded = true, elapsedMillis = 700, isReducedMotion = false),
        )
    }

    @Test
    fun `with animations off only the load holds the splash`() {
        assertTrue(isSplashDone(isRecreation = false, isYardLoaded = true, elapsedMillis = 0, isReducedMotion = true))
    }

    @Test
    fun `a recreated activity is never held even if the yard never loads`() {
        assertTrue(isSplashDone(isRecreation = true, isYardLoaded = false, elapsedMillis = 0, isReducedMotion = false))
    }
}
