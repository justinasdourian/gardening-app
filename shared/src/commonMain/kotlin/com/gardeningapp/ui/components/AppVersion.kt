package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable

/** The installed app's version name, such as "1.4.1". */
@Composable
expect fun appVersion(): String
