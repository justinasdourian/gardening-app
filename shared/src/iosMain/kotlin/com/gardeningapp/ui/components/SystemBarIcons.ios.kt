package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

/** The window's one status bar, which every screen and dialog claims. Previews have none. */
val LocalStatusIconClaims = staticCompositionLocalOf<StatusIconClaims?> { null }

@Composable
actual fun SystemBarIcons(areStatusIconsWhite: Boolean) {
    val claims = LocalStatusIconClaims.current ?: return
    val owner = remember { Any() }
    // After each composition, so a newly shown screen goes on top and a change of color keeps its place.
    SideEffect { claims.claim(owner, areStatusIconsWhite) }
    DisposableEffect(claims, owner) {
        onDispose { claims.release(owner) }
    }
}
