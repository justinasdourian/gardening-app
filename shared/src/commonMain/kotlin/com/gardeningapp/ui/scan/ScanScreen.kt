package com.gardeningapp.ui.scan

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.scan_back_hint
import com.gardeningapp.shared.resources.scan_back_title
import com.gardeningapp.shared.resources.scan_close
import com.gardeningapp.shared.resources.scan_flash
import com.gardeningapp.shared.resources.scan_front_hint
import com.gardeningapp.shared.resources.scan_front_title
import com.gardeningapp.shared.resources.scan_hold_still
import com.gardeningapp.shared.resources.scan_reading
import com.gardeningapp.shared.resources.scan_retake_back
import com.gardeningapp.shared.resources.scan_retake_front
import com.gardeningapp.shared.resources.scan_step
import com.gardeningapp.shared.resources.scan_step_description
import com.gardeningapp.shared.resources.scan_take_photo
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.seeds.SeedsToast
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Marks the framing guide for tests, which read its size. */
internal const val FRAME_TAG = "frame"

private val CloseIcon = strokeIcon("Close", "M6 6l12 12M18 6L6 18")
private val FlashIcon = strokeIcon("Flash", "M13 3L6 13.5h5L10 21l7-10.5h-5z")

private val FrameArm = 40.dp
private val FrameStroke = 4.dp
private val FrameOutline = 1.5.dp
private val FrameCorner = 12.dp
private val ShutterSize = 84.dp
private val ShutterRing = 4.dp
private val ShutterGap = 6.dp
private val ThumbnailWidth = 48.dp
private val ThumbnailHeight = 66.dp
private val ThumbnailCorner = 6.dp

/** A packet's width over its height. */
private const val PACKET_RATIO = 0.72f

/** The frame takes this much of the preview's width, or of the height above the hint when that is tighter. */
private const val FRAME_WIDTH_SHARE = 0.88f
private const val FRAME_HEIGHT_SHARE = 0.96f

private const val BLINK_ALPHA = 0.85f
private const val BLINK_MILLIS = 250
private const val HINT_SCRIM = 0.6f
private const val HINT_MAX_SCALE = 1.3f
private const val READING_SCRIM = 0.62f

/** From this font scale up the step count drops under the title, so the title never cuts off. */
private const val STACK_FROM_FONT_SCALE = 1.5f

/**
 * The camera: which side it wants, a frame to fill, the shutter and the photos already taken. [preview] is the
 * live view, a slot so this screen can be shown and tested without a camera. [isHoldingStill] covers the wait
 * between the shutter and the picture, and the preview blinks each time [exposures] goes up.
 */
@Composable
fun ScanScreen(
    step: ScanStep,
    thumbnails: ScanThumbnails,
    isShutterEnabled: Boolean,
    isFlashOn: Boolean,
    onShutter: () -> Unit,
    onFlashToggle: () -> Unit,
    onRetake: (PacketSide) -> Unit,
    onRetry: () -> Unit,
    onTypeIn: () -> Unit,
    onClose: () -> Unit,
    preview: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    toast: String? = null,
    isHoldingStill: Boolean = false,
    exposures: Int = 0,
) {
    val colors = GardenTheme.colors
    val side = (step as? ScanStep.Capturing)?.side ?: PacketSide.Back
    Surface(modifier = modifier.fillMaxSize(), color = colors.cameraBackground, contentColor = colors.onCamera) {
        Box {
            Column(modifier = Modifier.safeDrawingPadding()) {
                CameraHeader(side, onClose)
                // Clipped, so a preview scaled to fill a short box can't draw over the header or the hint.
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
                ) {
                    preview(Modifier.fillMaxSize())
                    FramingGuide(side, toast)
                    Blink(exposures)
                    if (step == ScanStep.Reading) ReadingOverlay()
                }
                Hint(side, isHoldingStill)
                CameraControls(
                    thumbnails = thumbnails,
                    isShutterEnabled = isShutterEnabled && step is ScanStep.Capturing,
                    isFlashOn = isFlashOn,
                    onShutter = onShutter,
                    onFlashToggle = onFlashToggle,
                    onRetake = onRetake,
                )
            }
            if (step == ScanStep.NothingRead) NothingReadSheet(onRetry, onTypeIn)
        }
    }
}

@Composable
private fun CameraHeader(side: PacketSide, onClose: () -> Unit) {
    val number = side.ordinal + 1
    val count = PacketSide.entries.size
    val isStacked = LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE
    val description = stringResource(Res.string.scan_step_description, number, count)
    val title: @Composable () -> Unit = {
        Text(
            text = stringResource(
                if (side == PacketSide.Front) Res.string.scan_front_title else Res.string.scan_back_title,
            ),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val progress: @Composable () -> Unit = {
        Text(
            text = stringResource(Res.string.scan_step, number, count),
            style = MaterialTheme.typography.bodyMedium,
            color = GardenTheme.colors.onCameraVariant,
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = Spacing.Small)) {
        IconButton(onClick = onClose) {
            Icon(CloseIcon, contentDescription = stringResource(Res.string.scan_close))
        }
        if (isStacked) {
            Column(modifier = Modifier.padding(vertical = Spacing.Small)) {
                title()
                progress()
            }
        } else {
            Box(modifier = Modifier.weight(1f).padding(vertical = Spacing.Large)) { title() }
            Box(modifier = Modifier.padding(end = Spacing.Small)) { progress() }
        }
    }
}

/** The frame, as large as a packet fits, so the packet can be held close enough to read. */
@Composable
private fun FramingGuide(side: PacketSide, toast: String?) {
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        val width = minOf(maxWidth * FRAME_WIDTH_SHARE, maxHeight * FRAME_HEIGHT_SHARE * PACKET_RATIO)
        CornerMarks(Modifier.size(width, width / PACKET_RATIO).testTag(FRAME_TAG))
        // Low, by the controls, so it never crowds the header and its step count.
        toast?.let { SeedsToast(it, Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.Small)) }
    }
}

/** A short white flash over the preview: the picture is taken, and the packet can move. */
@Composable
private fun Blink(exposures: Int) {
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(exposures) {
        if (exposures > 0) {
            alpha.snapTo(BLINK_ALPHA)
            alpha.animateTo(0f, tween(BLINK_MILLIS))
        }
    }
    val color = GardenTheme.colors.onCamera
    Canvas(modifier = Modifier.fillMaxSize()) { drawRect(color, alpha = alpha.value) }
}

@Composable
private fun Hint(side: PacketSide, isHoldingStill: Boolean, modifier: Modifier = Modifier) {
    val hint = when {
        isHoldingStill -> Res.string.scan_hold_still
        side == PacketSide.Front -> Res.string.scan_front_hint
        else -> Res.string.scan_back_hint
    }
    val density = LocalDensity.current
    // The hint stops growing before it takes the room the frame needs to stay full width.
    val capped = Density(density.density, minOf(density.fontScale, HINT_MAX_SCALE))
    CompositionLocalProvider(LocalDensity provides capped) {
        Text(
            text = stringResource(hint),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = modifier
                .fillMaxWidth()
                .background(GardenTheme.colors.cameraBackground)
                .padding(horizontal = Spacing.Large, vertical = Spacing.Small),
        )
    }
}

/** The frame's four corners: one rounded rectangle, drawn once per corner and clipped to it. */
@Composable
private fun CornerMarks(modifier: Modifier = Modifier) {
    val color = GardenTheme.colors.onCamera
    val edge = GardenTheme.colors.cameraBackground
    Canvas(modifier = modifier) {
        val arm = FrameArm.toPx()
        val stroke = Stroke(width = FrameStroke.toPx())
        // A dark line either side, so the white still shows against a pale packet.
        val outline = Stroke(width = (FrameStroke + FrameOutline * 2).toPx())
        val radius = CornerRadius(FrameCorner.toPx())
        for (x in listOf(0f, size.width - arm)) {
            for (y in listOf(0f, size.height - arm)) {
                clipRect(x - stroke.width, y - stroke.width, x + arm + stroke.width, y + arm + stroke.width) {
                    drawRoundRect(edge, Offset.Zero, this.size, radius, style = outline)
                    drawRoundRect(color, Offset.Zero, this.size, radius, style = stroke)
                }
            }
        }
    }
}

@Composable
private fun ReadingOverlay() {
    val colors = GardenTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.Large, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize().background(colors.cameraBackground.copy(alpha = READING_SCRIM)),
    ) {
        LinearProgressIndicator(color = colors.onCamera, trackColor = colors.onCameraVariant.copy(alpha = HINT_SCRIM))
        Text(
            text = stringResource(Res.string.scan_reading),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun CameraControls(
    thumbnails: ScanThumbnails,
    isShutterEnabled: Boolean,
    isFlashOn: Boolean,
    onShutter: () -> Unit,
    onFlashToggle: () -> Unit,
    onRetake: (PacketSide) -> Unit,
) {
    val colors = GardenTheme.colors
    // A box, so the shutter stays in the middle however many photos sit beside it.
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.Large, vertical = Spacing.Medium)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            thumbnails.front?.let {
                Thumbnail(it, stringResource(Res.string.scan_retake_front)) { onRetake(PacketSide.Front) }
            }
            thumbnails.back?.let {
                Thumbnail(it, stringResource(Res.string.scan_retake_back)) { onRetake(PacketSide.Back) }
            }
        }
        Shutter(isShutterEnabled, onShutter, Modifier.align(Alignment.Center))
        IconButton(
            onClick = onFlashToggle,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(ThumbnailWidth, ThumbnailHeight)
                .semantics { toggleableState = ToggleableState(isFlashOn) },
        ) {
            Icon(
                FlashIcon,
                contentDescription = stringResource(Res.string.scan_flash),
                tint = if (isFlashOn) colors.noticeIcon else colors.onCamera,
            )
        }
    }
}

@Composable
private fun Shutter(isEnabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = GardenTheme.colors
    val description = stringResource(Res.string.scan_take_photo)
    val fill = if (isEnabled) colors.onCamera else colors.onCameraVariant
    Box(
        modifier = modifier
            .size(ShutterSize)
            .border(ShutterRing, colors.onCamera, CircleShape)
            .clip(CircleShape)
            .clickable(enabled = isEnabled, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(ShutterRing + ShutterGap),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(fill, CircleShape))
    }
}

@Composable
private fun Thumbnail(photo: ImageBitmap, description: String, onClick: () -> Unit) {
    Image(
        bitmap = photo,
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(ThumbnailWidth, ThumbnailHeight)
            .clip(RoundedCornerShape(ThumbnailCorner))
            .clickable(onClick = onClick),
    )
}

@Preview
@Composable
private fun ScanScreenPreview() {
    GardenTheme {
        ScanScreen(
            step = ScanStep.Capturing(PacketSide.Back),
            thumbnails = ScanThumbnails(),
            isShutterEnabled = true,
            isFlashOn = false,
            onShutter = {},
            onFlashToggle = {},
            onRetake = {},
            onRetry = {},
            onTypeIn = {},
            onClose = {},
            preview = { Box(it) },
        )
    }
}
