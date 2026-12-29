package com.gardeningapp

import androidx.compose.runtime.staticCompositionLocalOf

/** The app's [AppContainer], for the routes to build their view models from. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("No AppContainer was provided") }
