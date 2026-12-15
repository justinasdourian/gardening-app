package com.gardeningapp.ui.scan

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.seeds.SeedsToast
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val CloseIcon = strokeIcon("Close", "M6 6l12 12M18 6L6 18")
private val FlashIcon = strokeIcon("Flash", "M13 3L6 13.5h5L10 21l7-10.5h-5z")

private val FrameWidth = 290.dp
private val FrameHeight = 380.dp
private val FrameArm = 40.dp
private val FrameStroke = 4.dp
private val FrameCorner = 12.dp
private val ShutterSize = 72.dp
private val ShutterRing = 4.dp
private val ShutterGap = 6.dp
private val ThumbnailWidth = 48.dp
private val ThumbnailHeight = 66.dp
private val ThumbnailCorner = 6.dp

private const val HINT_SCRIM = 0.6f
private const val READING_SCRIM = 0.62f

/** From this font scale up the step count drops under the title, so the title never cuts off. */
private const val STACK_FROM_FONT_SCALE = 1.5f

/**
 * The camera: which side it wants, a frame to fill, the shutter and the photo already taken. [preview] is the
 * live view, a slot so this screen can be shown and tested without a camera.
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
) {
    val colors = GardenTheme.colors
    val side = (step as? ScanStep.Capturing)?.side ?: PacketSide.Back
    Surface(modifier = modifier.fillMaxSize(), color = colors.cameraBackground, contentColor = colors.onCamera) {
        Box {
            Column(modifier = Modifier.safeDrawingPadding()) {
                CameraHeader(side, onClose)
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    preview(Modifier.fillMaxSize())
                    CornerMarks(Modifier.size(FrameWidth, FrameHeight))
                    Hint(side, Modifier.align(Alignment.BottomCenter))
                    toast?.let { SeedsToast(it, Modifier.align(Alignment.TopCenter).padding(top = Spacing.Small)) }
                    if (step == ScanStep.Reading) ReadingOverlay()
                }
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
    val description = stringResource(R.string.scan_step_description, number, count)
    val title: @Composable () -> Unit = {
        Text(
            text = stringResource(
                if (side == PacketSide.Front) R.string.scan_front_title else R.string.scan_back_title,
            ),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
    val progress: @Composable () -> Unit = {
        Text(
            text = stringResource(R.string.scan_step, number, count),
            style = MaterialTheme.typography.bodyMedium,
            color = GardenTheme.colors.onCameraVariant,
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = Spacing.Small)) {
        IconButton(onClick = onClose) {
            Icon(CloseIcon, contentDescription = stringResource(R.string.scan_close))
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

@Composable
private fun Hint(side: PacketSide, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(if (side == PacketSide.Front) R.string.scan_front_hint else R.string.scan_back_hint),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .background(GardenTheme.colors.cameraBackground.copy(alpha = HINT_SCRIM))
            .padding(horizontal = Spacing.Large, vertical = Spacing.Small),
    )
}

/** The frame's four corners: one rounded rectangle, drawn once per corner and clipped to it. */
@Composable
private fun CornerMarks(modifier: Modifier = Modifier) {
    val color = GardenTheme.colors.onCamera
    Canvas(modifier = modifier) {
        val arm = FrameArm.toPx()
        val stroke = Stroke(width = FrameStroke.toPx())
        val radius = CornerRadius(FrameCorner.toPx())
        for (x in listOf(0f, size.width - arm)) {
            for (y in listOf(0f, size.height - arm)) {
                clipRect(x - stroke.width, y - stroke.width, x + arm + stroke.width, y + arm + stroke.width) {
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
            text = stringResource(R.string.scan_reading),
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.Large, vertical = Spacing.Medium),
    ) {
        Box(modifier = Modifier.size(ThumbnailWidth, ThumbnailHeight)) {
            thumbnails.front?.let {
                Thumbnail(it, stringResource(R.string.scan_retake_front)) { onRetake(PacketSide.Front) }
            }
        }
        Shutter(isShutterEnabled, onShutter)
        IconButton(
            onClick = onFlashToggle,
            modifier = Modifier
                .size(ThumbnailWidth, ThumbnailHeight)
                .semantics { toggleableState = ToggleableState(isFlashOn) },
        ) {
            Icon(
                FlashIcon,
                contentDescription = stringResource(R.string.scan_flash),
                tint = if (isFlashOn) colors.noticeIcon else colors.onCamera,
            )
        }
    }
}

@Composable
private fun Shutter(isEnabled: Boolean, onClick: () -> Unit) {
    val colors = GardenTheme.colors
    val description = stringResource(R.string.scan_take_photo)
    val fill = if (isEnabled) colors.onCamera else colors.onCameraVariant
    Box(
        modifier = Modifier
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
private fun Thumbnail(photo: Bitmap, description: String, onClick: () -> Unit) {
    Image(
        bitmap = photo.asImageBitmap(),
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
