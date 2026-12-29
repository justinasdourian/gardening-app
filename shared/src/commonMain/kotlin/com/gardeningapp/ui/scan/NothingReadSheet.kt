package com.gardeningapp.ui.scan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.scan_no_read_body
import com.gardeningapp.shared.resources.scan_no_read_retry
import com.gardeningapp.shared.resources.scan_no_read_title
import com.gardeningapp.shared.resources.scan_type_it_in
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val SheetCorner = 26.dp
private val ButtonHeight = 48.dp
private val OutlineWidth = 1.5.dp
private const val SCRIM = 0.45f

/** From this font scale up the two buttons stack. */
private const val STACK_FROM_FONT_SCALE = 1.5f

/** Over the camera when neither side gave up a word: try the photos again, or type the packet in. */
@Composable
fun NothingReadSheet(onRetry: () -> Unit, onTypeIn: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM))
            // Swallows taps, so the camera controls behind are out of reach.
            .clickable(interactionSource = null, indication = null) {},
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
                modifier = Modifier.navigationBarsPadding().padding(Spacing.ExtraLarge),
            ) {
                Text(
                    text = stringResource(Res.string.scan_no_read_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(Res.string.scan_no_read_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Buttons(onRetry, onTypeIn)
            }
        }
    }
}

@Composable
private fun Buttons(onRetry: () -> Unit, onTypeIn: () -> Unit) {
    val typeIn: @Composable (Modifier) -> Unit = {
        OutlinedButton(
            onClick = onTypeIn,
            modifier = it.heightIn(min = ButtonHeight),
            border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.primary),
        ) {
            Text(stringResource(Res.string.scan_type_it_in), fontWeight = FontWeight.SemiBold)
        }
    }
    val retry: @Composable (Modifier) -> Unit = {
        Button(onClick = onRetry, modifier = it.heightIn(min = ButtonHeight)) {
            Text(stringResource(Res.string.scan_no_read_retry), fontWeight = FontWeight.SemiBold)
        }
    }
    if (LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
            retry(Modifier.fillMaxWidth())
            typeIn(Modifier.fillMaxWidth())
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
            typeIn(Modifier.weight(1f))
            retry(Modifier.weight(1f))
        }
    }
}

@Preview
@Composable
private fun NothingReadSheetPreview() {
    GardenTheme { NothingReadSheet(onRetry = {}, onTypeIn = {}) }
}
