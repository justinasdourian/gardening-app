package com.gardeningapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.cannot_undo
import org.jetbrains.compose.resources.stringResource

/** What a confirmation says, ending in "You can’t undo this." in bold red. */
@Composable
fun UndoWarningText(body: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val warning = stringResource(Res.string.cannot_undo)
    val red = MaterialTheme.colorScheme.error
    Text(
        text = buildAnnotatedString {
            append(body)
            append('\n')
            withStyle(SpanStyle(color = red, fontWeight = FontWeight.Bold)) { append(warning) }
        },
        modifier = modifier,
        color = color,
    )
}
