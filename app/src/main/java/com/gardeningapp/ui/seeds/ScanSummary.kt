package com.gardeningapp.ui.seeds

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_form_scan_again
import com.gardeningapp.shared.resources.packet_form_scan_filled
import com.gardeningapp.shared.resources.packet_form_scan_list_more
import com.gardeningapp.shared.resources.packet_form_scan_list_two
import com.gardeningapp.shared.resources.packet_form_scan_no_crop
import com.gardeningapp.shared.resources.packet_form_scan_retake
import com.gardeningapp.shared.resources.packet_form_scan_unread
import com.gardeningapp.shared.resources.scan_retake_back
import com.gardeningapp.shared.resources.scan_retake_front
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.scan.PacketSide
import com.gardeningapp.ui.scan.ScanThumbnails
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal val InfoIcon = strokeIcon("Info", "M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 1 0 0-17zM12 11v5M12 8v.01")
private val PhotoWidth = 44.dp
private val PhotoHeight = 60.dp
private val PhotoCorner = 4.dp

/** From this font scale up the photos, the note and Scan again stack. */
private const val STACK_FROM_FONT_SCALE = 1.5f

/** Above a scanned packet's form: the two photos, Scan again, and a line naming what couldn't be read. */
@Composable
fun ScanSummary(
    thumbnails: ScanThumbnails,
    report: ScanReport,
    onRetake: (PacketSide) -> Unit,
    onScanAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        PhotoStrip(thumbnails, onRetake, onScanAgain)
        val warnings = buildList {
            if (report.isCropMissing) add(stringResource(Res.string.packet_form_scan_no_crop))
            if (report.unread.isNotEmpty()) {
                val names = joined(report.unread.map { stringResource(it.labelRes) })
                add(pluralStringResource(Res.plurals.packet_form_scan_unread, report.unread.size, names))
            }
        }
        if (warnings.isNotEmpty()) Notice(warnings)
    }
}

/** "year", "year or spacing", "variety, year or spacing". */
@Composable
private fun joined(names: List<String>): String {
    var text = names.last()
    if (names.size > 1) text = stringResource(Res.string.packet_form_scan_list_two, names[names.size - 2], text)
    for (name in names.dropLast(2).asReversed()) {
        text = stringResource(Res.string.packet_form_scan_list_more, name, text)
    }
    return text
}

@Composable
private fun PhotoStrip(thumbnails: ScanThumbnails, onRetake: (PacketSide) -> Unit, onScanAgain: () -> Unit) {
    val photos: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
            thumbnails.front?.let {
                Photo(it, stringResource(Res.string.scan_retake_front)) { onRetake(PacketSide.Front) }
            }
            thumbnails.back?.let {
                Photo(it, stringResource(Res.string.scan_retake_back)) { onRetake(PacketSide.Back) }
            }
        }
    }
    val note: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
            Text(stringResource(Res.string.packet_form_scan_filled), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(Res.string.packet_form_scan_retake),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val again: @Composable () -> Unit = {
        TextButton(onClick = onScanAgain) {
            Text(stringResource(Res.string.packet_form_scan_again), fontWeight = FontWeight.SemiBold)
        }
    }
    Surface(shape = MaterialTheme.shapes.large, color = GardenTheme.colors.quietPanel) {
        if (LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE) {
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
                modifier = Modifier.fillMaxWidth().padding(Spacing.Medium),
            ) {
                photos()
                note(Modifier)
                again()
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
                modifier = Modifier.fillMaxWidth().padding(Spacing.Medium),
            ) {
                photos()
                note(Modifier.weight(1f))
                again()
            }
        }
    }
}

@Composable
private fun Photo(bitmap: Bitmap, description: String, onClick: () -> Unit) {
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(PhotoWidth, PhotoHeight)
            .clip(RoundedCornerShape(PhotoCorner))
            .clickable(onClick = onClick),
    )
}

@Composable
private fun Notice(lines: List<String>) {
    val colors = GardenTheme.colors
    Surface(shape = MaterialTheme.shapes.large, color = colors.noticeContainer, contentColor = colors.noticeContent) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            modifier = Modifier.fillMaxWidth().padding(Spacing.Medium),
        ) {
            Icon(InfoIcon, contentDescription = null, tint = colors.noticeIcon)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Preview
@Composable
private fun ScanSummaryPreview() {
    GardenTheme {
        ScanSummary(
            thumbnails = ScanThumbnails(),
            report = ScanReport(isCropMissing = false, unread = listOf(ScanField.Year, ScanField.DaysToMaturity)),
            onRetake = {},
            onScanAgain = {},
        )
    }
}
