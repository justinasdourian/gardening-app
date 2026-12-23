package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection

private val TextButtonStart = ButtonDefaults.TextButtonContentPadding.calculateStartPadding(LayoutDirection.Ltr)

/** Moves a text button, or a row that starts with one, so its label lines up with the text above it. */
fun Modifier.outdentTextButton(): Modifier = offset(x = -TextButtonStart)
