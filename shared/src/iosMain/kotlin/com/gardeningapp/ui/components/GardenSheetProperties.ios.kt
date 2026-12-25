package com.gardeningapp.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheetProperties

// A sheet shares the app's one window here, so the status bar keeps the color the screen gave it.
@OptIn(ExperimentalMaterial3Api::class)
actual val GardenSheetProperties: ModalBottomSheetProperties = ModalBottomSheetProperties()
