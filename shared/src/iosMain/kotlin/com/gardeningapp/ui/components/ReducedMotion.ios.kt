package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun rememberIsReducedMotion(): Boolean = remember { UIAccessibilityIsReduceMotionEnabled() }
