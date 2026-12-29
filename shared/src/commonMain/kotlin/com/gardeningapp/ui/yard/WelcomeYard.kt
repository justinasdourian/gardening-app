package com.gardeningapp.ui.yard

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.app_name
import com.gardeningapp.shared.resources.heirloom_wordmark
import com.gardeningapp.shared.resources.yard_empty_action
import com.gardeningapp.shared.resources.yard_empty_body
import com.gardeningapp.shared.resources.yard_empty_title
import com.gardeningapp.ui.components.HeirloomMark
import com.gardeningapp.ui.components.rememberIsReducedMotion
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val WelcomeMarkWidth = 120.dp
private val WelcomeMarkHeight = 110.dp
private val WordmarkWidth = 240.dp
private val RiseLift = 12.dp

/**
 * The first-launch welcome: the mark fades in, the wordmark writes on, then the invitation to add a bed rises in.
 * A tap anywhere skips to the end. With animations off it shows the end at once. See "Motion" in
 * docs/shipped/heirloom/tech-spec.md.
 */
@Composable
fun WelcomeYard(start: WelcomeStart, onAddBedClick: () -> Unit, modifier: Modifier = Modifier) {
    val isReduced = rememberIsReducedMotion()
    var elapsedMillis by remember { mutableLongStateOf(0L) }
    // Saved so that leaving the Garden tab and coming back shows the end instead of replaying the welcome.
    var isEnded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(start, isReduced) {
        if (isReduced || start == WelcomeStart.ShowEnd) {
            isEnded = true
        } else if (start == WelcomeStart.Play) {
            val begin = withFrameMillis { it }
            while (!isEnded && elapsedMillis < WelcomeTimeline.END_MILLIS) {
                elapsedMillis = withFrameMillis { it } - begin
            }
            isEnded = true
        }
    }
    // Leaving mid-welcome counts as seeing it: coming back shows the end.
    DisposableEffect(Unit) { onDispose { isEnded = true } }
    val frame = WelcomeTimeline.at(if (isEnded) WelcomeTimeline.END_MILLIS else elapsedMillis)
    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isEnded) { if (!isEnded) detectTapGestures { isEnded = true } }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.ExtraLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Lockup(frame)
        Invitation(frame.riseFraction, onAddBedClick)
    }
}

/** The mark over the wordmark, which TalkBack reads as one "Heirloom". */
@Composable
private fun Lockup(frame: WelcomeFrame) {
    val name = stringResource(Res.string.app_name)
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = name },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeirloomMark(Modifier.size(WelcomeMarkWidth, WelcomeMarkHeight).alpha(frame.markAlpha))
        Image(
            painter = painterResource(Res.drawable.heirloom_wordmark),
            contentDescription = null,
            modifier = Modifier
                .width(WordmarkWidth)
                // The write-on reveals the lettering from the left.
                .drawWithContent {
                    clipRect(right = size.width * frame.writeFraction) { this@drawWithContent.drawContent() }
                },
        )
    }
}

/** The title, body and button, rising in. Left out of the accessibility tree until they start to show. */
@Composable
private fun Invitation(rise: Float, onAddBedClick: () -> Unit) {
    Column(
        modifier = Modifier
            .then(if (rise == 0f) Modifier.clearAndSetSemantics {} else Modifier)
            .graphicsLayer {
                alpha = rise
                translationY = (1f - rise) * RiseLift.toPx()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        Text(text = stringResource(Res.string.yard_empty_title), style = MaterialTheme.typography.titleLarge)
        Text(
            text = stringResource(Res.string.yard_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onAddBedClick, enabled = rise > 0f, modifier = Modifier.padding(top = Spacing.Small)) {
            Icon(YardIcons.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Small))
            Text(stringResource(Res.string.yard_empty_action))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WelcomeYardPreview() {
    GardenTheme { WelcomeYard(start = WelcomeStart.ShowEnd, onAddBedClick = {}) }
}
