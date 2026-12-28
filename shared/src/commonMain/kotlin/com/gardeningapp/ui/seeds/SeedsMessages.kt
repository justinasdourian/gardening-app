package com.gardeningapp.ui.seeds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.CropNames
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.seeds_empty_action
import com.gardeningapp.shared.resources.seeds_empty_body
import com.gardeningapp.shared.resources.seeds_empty_scan
import com.gardeningapp.shared.resources.seeds_empty_title
import com.gardeningapp.shared.resources.seeds_empty_type
import com.gardeningapp.shared.resources.seeds_no_match_action
import com.gardeningapp.shared.resources.seeds_no_match_body
import com.gardeningapp.shared.resources.seeds_no_match_title
import com.gardeningapp.ui.components.HeirloomMark
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val MessageMargin = 32.dp
private val ButtonHeight = 48.dp
private val OutlineWidth = 1.5.dp
private val ToastCorner = 16.dp

/** Above the Add a packet button, which sits 16 dp over the tab bar. */
internal val SeedsToastBottom = 84.dp

/** The first-visit state: what the tab is for, and the one thing to do. */
@Composable
internal fun NoSeedsYet(canScan: Boolean, onScan: () -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    CenteredMessage(
        title = stringResource(Res.string.seeds_empty_title),
        icon = { HeirloomMark() },
        body = stringResource(Res.string.seeds_empty_body),
        modifier = modifier.padding(top = Spacing.ExtraExtraLarge),
    ) {
        val primary = Modifier.fillMaxWidth().heightIn(min = ButtonHeight)
        Button(
            onClick = if (canScan) onScan else onAdd,
            modifier = primary,
            // Less at the sides than usual, so its words fit on a small phone at large text.
            contentPadding = PaddingValues(horizontal = Spacing.Small, vertical = Spacing.Small),
        ) {
            val label = if (canScan) Res.string.seeds_empty_scan else Res.string.seeds_empty_action
            Text(stringResource(label), fontWeight = FontWeight.SemiBold)
        }
        if (canScan) {
            TextButton(onClick = onAdd, modifier = Modifier.heightIn(min = ButtonHeight)) {
                Text(stringResource(Res.string.seeds_empty_type), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** A search that found nothing, with an offer to add what was typed. */
@Composable
internal fun NoSeedsMatch(query: String, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val typed = CropNames.clean(query)
    CenteredMessage(
        title = stringResource(Res.string.seeds_no_match_title, typed),
        body = stringResource(Res.string.seeds_no_match_body),
        modifier = modifier.padding(top = MessageMargin, bottom = Spacing.Large),
    ) {
        OutlinedButton(
            onClick = onAdd,
            modifier = Modifier.heightIn(min = ButtonHeight),
            border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        ) {
            Text(
                text = stringResource(Res.string.seeds_no_match_action, typed.replaceFirstChar { it.uppercase() }),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun CenteredMessage(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {},
    action: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = MessageMargin),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium, Alignment.Top),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon()
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

/** A short message in an Ink pill, such as "Sungold 2026 added." */
@Composable
fun SeedsToast(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.padding(horizontal = Spacing.Large),
        shape = RoundedCornerShape(ToastCorner),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(PaddingValues(horizontal = Spacing.Large, vertical = Spacing.Medium)),
        )
    }
}
