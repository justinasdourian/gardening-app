package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * Keeps the tab bar away while [isHidden] is true. The shell gets the question, not an answer: it reads the screen's
 * state itself, so the bar comes and goes in the same frame as whatever covers its place. [isHidden] must read
 * Compose state. See "App shell and tabs" in docs/decisions/screens.md.
 */
@Composable
fun HideTabBarWhile(onTabBarHiddenProvide: (isHidden: () -> Boolean) -> Unit, isHidden: () -> Boolean) {
    val currentOnProvide by rememberUpdatedState(onTabBarHiddenProvide)
    val currentIsHidden by rememberUpdatedState(isHidden)
    DisposableEffect(Unit) {
        currentOnProvide { currentIsHidden() }
        onDispose { currentOnProvide { false } }
    }
}
