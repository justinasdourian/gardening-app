package com.gardeningapp

/** How long the launch splash stays up at least, so the icon's pop (it ends at 700 ms) isn't cut off. */
const val SPLASH_MIN_MILLIS = 700L

/**
 * Whether the launch splash may leave: the yard has loaded and, unless animations are off, [SPLASH_MIN_MILLIS]
 * have passed since launch. With animations off the icon is already in its end state, so only the load holds it.
 */
fun isSplashDone(isYardLoaded: Boolean, elapsedMillis: Long, isReducedMotion: Boolean): Boolean =
    isYardLoaded && (isReducedMotion || elapsedMillis >= SPLASH_MIN_MILLIS)
