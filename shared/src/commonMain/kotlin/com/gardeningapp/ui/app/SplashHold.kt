package com.gardeningapp.ui.app

/** How long the launch splash stays up at least, so the icon's pop (it ends at 700 ms) isn't cut off. */
const val SPLASH_MIN_MILLIS = 700L

/** How long the splash takes to fade out. */
const val SPLASH_FADE_MILLIS = 300

/**
 * Whether the launch splash may leave. A recreated Android activity (rotation, dark mode, process death) has nothing
 * to hold for: the yard may never load on the tab it restores, so [isRecreation] always releases it. Otherwise the
 * yard must have loaded and, unless animations are off, [SPLASH_MIN_MILLIS] must have passed since launch. With
 * animations off the icon is already in its end state, so only the load holds it.
 */
fun isSplashDone(isRecreation: Boolean, isYardLoaded: Boolean, elapsedMillis: Long, isReducedMotion: Boolean): Boolean =
    isRecreation || (isYardLoaded && (isReducedMotion || elapsedMillis >= SPLASH_MIN_MILLIS))
