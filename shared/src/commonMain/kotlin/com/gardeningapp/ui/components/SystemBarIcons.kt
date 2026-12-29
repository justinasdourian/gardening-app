package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable

/**
 * The status bar's icons are dark. With [areStatusIconsWhite] they are white for as long as this is shown. In a
 * dialog it also keeps the dialog's own bars readable.
 */
@Composable
expect fun SystemBarIcons(areStatusIconsWhite: Boolean = false)
