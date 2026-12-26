@file:OptIn(ExperimentalForeignApi::class)

package com.gardeningapp.ui.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.gardeningapp.AppContainer
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.ui.components.LocalStatusIconClaims
import com.gardeningapp.ui.components.StatusIconClaims
import com.gardeningapp.ui.components.calyxPaths
import com.gardeningapp.ui.components.drawCalyx
import com.gardeningapp.ui.components.rememberIsReducedMotion
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.yard.WelcomeStart
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image as SkiaImage
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.posix.memcpy

// As the launch screen draws LaunchMark, on the designer's 160 point canvas.
private val LaunchSize = 160.dp
private const val LAUNCH_CANVAS = 160f

// The mark's corner on that canvas, in the mark's own units.
private const val MARK_LEFT = 20f
private const val MARK_TOP = 25f

// The point of the canvas that the calyx grows from, (80, 54).
private val CalyxPivot = TransformOrigin(0.5f, 0.3375f)

// The same pop as Android's splash_calyx_pop.xml.
private const val POP_DELAY_MILLIS = 250
private const val GROW_MILLIS = 315
private const val SETTLE_MILLIS = 135
private const val POP_OVERSHOOT = 1.18f
private val DecelerateCubic = Easing { 1f - (1f - it).pow(3) }
private val AccelerateDecelerate = Easing { (cos((it + 1) * PI) / 2 + 0.5).toFloat() }

/**
 * [HeirloomApp] behind a launch layer, which looks like the iPhone's still launch screen until the calyx has
 * popped on and the yard has loaded, then fades. A notification's planting opens once the layer is gone, since
 * its sheet would cover the layer. Android does this with its system splash.
 */
@Composable
internal fun LaunchedApp(
    container: AppContainer,
    claims: StatusIconClaims,
    link: PlantingLink?,
    onLinkOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isYardLoaded by remember { mutableStateOf(false) }
    var isLeaving by remember { mutableStateOf(false) }
    var isGone by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalStatusIconClaims provides claims) {
        Box(modifier = modifier.fillMaxSize()) {
            HeirloomApp(
                container = container,
                welcomeStart = if (isLeaving) WelcomeStart.Play else WelcomeStart.WaitForSplash,
                // VoiceOver mustn't read what she can't see yet.
                modifier = if (isLeaving) Modifier else Modifier.clearAndSetSemantics {},
                onYardLoad = { isYardLoaded = true },
                link = link.takeIf { isGone },
                onLinkOpen = onLinkOpen,
            )
            if (!isGone) {
                LaunchLayer(isYardLoaded, onLeave = { isLeaving = true }, onFinish = { isGone = true })
            }
        }
    }
}

/** If the yard never loads it stays, as Android's splash does. */
@Composable
private fun LaunchLayer(isYardLoaded: Boolean, onLeave: () -> Unit, onFinish: () -> Unit) {
    val isReducedMotion = rememberIsReducedMotion()
    val calyxScale = remember { Animatable(if (isReducedMotion) 1f else 0f) }
    val opacity = remember { Animatable(1f) }
    var elapsedMillis by remember { mutableLongStateOf(0L) }
    val currentOnLeave by rememberUpdatedState(onLeave)
    val currentOnFinish by rememberUpdatedState(onFinish)
    val claims = LocalStatusIconClaims.current
    DisposableEffect(claims) {
        claims?.cover()
        onDispose { claims?.uncover() }
    }
    LaunchedEffect(Unit) {
        if (!isReducedMotion) {
            calyxScale.animateTo(POP_OVERSHOOT, tween(GROW_MILLIS, POP_DELAY_MILLIS, DecelerateCubic))
            calyxScale.animateTo(1f, tween(SETTLE_MILLIS, easing = AccelerateDecelerate))
        }
        // The end of the pop, however late the first frames were.
        elapsedMillis = SPLASH_MIN_MILLIS
    }
    val isDone = isSplashDone(isRecreation = false, isYardLoaded, elapsedMillis, isReducedMotion)
    LaunchedEffect(isDone) {
        if (!isDone) return@LaunchedEffect
        currentOnLeave()
        opacity.animateTo(0f, tween(SPLASH_FADE_MILLIS))
        currentOnFinish()
    }
    GardenTheme {
        // Touches stop here until the fade starts.
        val blocker = if (isDone) Modifier else Modifier.pointerInput(Unit) {}
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = opacity.value }
                // Blush, the launch screen's color.
                .background(GardenTheme.colors.mapBackground)
                .then(blocker),
            contentAlignment = Alignment.Center,
        ) {
            LaunchMark(calyxScale = { calyxScale.value })
        }
    }
}

/** The launch screen's picture, with its calyx drawn over it at [calyxScale]. */
@Composable
private fun LaunchMark(calyxScale: () -> Float) {
    val mark = remember { launchMarkPicture() }
    val (calyx, stem) = remember { calyxPaths() }
    Box(modifier = Modifier.size(LaunchSize)) {
        Image(bitmap = mark, contentDescription = null, modifier = Modifier.fillMaxSize())
        Canvas(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                transformOrigin = CalyxPivot
                scaleX = calyxScale()
                scaleY = calyxScale()
            },
        ) {
            scale(size.width / LAUNCH_CANVAS, pivot = Offset.Zero) {
                translate(MARK_LEFT, MARK_TOP) { drawCalyx(calyx, stem) }
            }
        }
    }
}

/** The asset catalog's LaunchMark, at the screen's scale. */
private fun launchMarkPicture(): ImageBitmap {
    val picture = requireNotNull(UIImage.imageNamed("LaunchMark")) { "No LaunchMark in the app" }
    val data = requireNotNull(UIImagePNGRepresentation(picture)) { "Couldn't encode" }
    val bytes = ByteArray(data.length.toInt())
    bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
    return SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
}
