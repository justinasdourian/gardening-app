package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.dismiss
import com.gardeningapp.shared.resources.highlight_empty
import com.gardeningapp.shared.resources.highlight_remaining
import com.gardeningapp.shared.resources.remove_confirm
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val BannerMinHeight = 48.dp

/**
 * Counts the plantings left to clear in [bedName] while they are outlined, and offers Remove once none are left.
 * [remaining] is live, so it drops as the user clears plantings.
 */
@Composable
fun HighlightBanner(
    bedName: String,
    remaining: Int,
    onRemoveClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = GardenTheme.colors.noticeContainer,
        contentColor = GardenTheme.colors.noticeContent,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = BannerMinHeight)
                .padding(start = Spacing.Large, top = Spacing.ExtraSmall, bottom = Spacing.ExtraSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            Icon(YardIcons.Notice, contentDescription = null, tint = GardenTheme.colors.noticeIcon)
            Text(
                text = if (remaining > 0) {
                    pluralStringResource(Res.plurals.highlight_remaining, remaining, remaining, bedName)
                } else {
                    stringResource(Res.string.highlight_empty, bedName)
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            if (remaining == 0) {
                TextButton(onClick = onRemoveClick) {
                    Text(stringResource(Res.string.remove_confirm), color = MaterialTheme.colorScheme.error)
                }
            }
            IconButton(onClick = onDismissClick) {
                Icon(YardIcons.Close, contentDescription = stringResource(Res.string.dismiss))
            }
        }
    }
}

@Preview
@Composable
private fun HighlightBannerPreview() {
    GardenTheme {
        HighlightBanner(
            bedName = "Garlic bed",
            remaining = 3,
            onRemoveClick = {},
            onDismissClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
