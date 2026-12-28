package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.ui.theme.GardenTheme

/** Text that wraps between words only: when one word is wider than the line, all of it is set smaller to fit. */
@Composable
internal fun WholeWordsText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val widest = text.split(' ').maxOf { textMeasurer.measure(it, style, softWrap = false).size.width }
        val scale = if (widest > constraints.maxWidth) constraints.maxWidth.toFloat() / widest * SPARE else 1f
        val fitted = if (scale < 1f) {
            style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale)
        } else {
            style
        }
        Text(text = text, style = fitted)
    }
}

/** Kept spare, since letters don't shrink in exact proportion. */
private const val SPARE = 0.97f

@Preview(widthDp = 160)
@Composable
private fun WholeWordsTextPreview() {
    GardenTheme { WholeWordsText("Buttercrunch", MaterialTheme.typography.headlineLarge) }
}
