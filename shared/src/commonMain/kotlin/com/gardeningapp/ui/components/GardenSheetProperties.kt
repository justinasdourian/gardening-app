package com.gardeningapp.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetProperties

/**
 * For every bottom sheet. A sheet opens in its own window over the red Garden header, so the status bar's icons
 * have to be asked to stay white there too.
 */
@OptIn(ExperimentalMaterial3Api::class)
val GardenSheetProperties = ModalBottomSheetProperties(
    isAppearanceLightStatusBars = false,
    isAppearanceLightNavigationBars = true,
)
