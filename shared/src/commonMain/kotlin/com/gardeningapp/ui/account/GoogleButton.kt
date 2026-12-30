package com.gardeningapp.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_google
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.GooglePalette
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val LogoSize = 20.dp
private val MinHeight = 54.dp
private val Outline = 1.dp

// Google's "G", on its 48 by 48 grid.
internal val GoogleLogo: ImageVector = ImageVector.Builder("Google", LogoSize, LogoSize, 48f, 48f).apply {
    listOf(
        GooglePalette.Blue to "M45.12 24.5c0-1.56-.14-3.06-.4-4.5H24v8.51h11.84c-.51 2.75-2.06 5.08-4.39 6.64v5.52" +
            "h7.11c4.16-3.83 6.56-9.47 6.56-16.17z",
        GooglePalette.Green to "M24 46c5.94 0 10.92-1.97 14.56-5.33l-7.11-5.52c-1.97 1.32-4.49 2.1-7.45 2.1-5.73 0" +
            "-10.58-3.87-12.31-9.07H4.34v5.7C7.96 41.07 15.4 46 24 46z",
        GooglePalette.Yellow to "M11.69 28.18C11.25 26.86 11 25.45 11 24s.25-2.86.69-4.18v-5.7H4.34C2.85 17.09 2 " +
            "20.45 2 24s.85 6.91 2.34 9.88l7.35-5.7z",
        GooglePalette.Red to "M24 10.75c3.23 0 6.13 1.11 8.41 3.29l6.31-6.31C34.91 4.18 29.93 2 24 2 15.4 2 7.96 " +
            "6.93 4.34 14.12l7.35 5.7c1.73-5.2 6.58-9.07 12.31-9.07z",
    ).forEach { (color, data) -> addPath(addPathNodes(data), fill = SolidColor(color)) }
}.build()

/** "Continue with Google", drawn by Google's rules. */
@Composable
fun GoogleButton(onClick: () -> Unit, modifier: Modifier = Modifier, text: String? = null) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = MinHeight),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = GooglePalette.Fill,
            contentColor = GooglePalette.Text,
        ),
        border = BorderStroke(Outline, GooglePalette.Outline),
    ) {
        Icon(GoogleLogo, contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(LogoSize))
        Text(
            text = text ?: stringResource(Res.string.account_google),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = Spacing.Medium),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GoogleButtonPreview() {
    GardenTheme { GoogleButton(onClick = {}) }
}
