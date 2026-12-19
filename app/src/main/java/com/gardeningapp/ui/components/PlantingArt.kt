package com.gardeningapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.planting.isPlanned
import com.gardeningapp.ui.theme.CropPalette
import com.gardeningapp.ui.theme.GardenTheme
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

private val AreaInset = 1.dp
private val AreaCorner = 3.dp
private val MaxIcon = 72.dp
private val DotsBelowCell = 18.dp
private val DetailMinIcon = 28.dp
private val LabelPadding = 4.dp
private val SeedSpacing = 11.dp
private val PlannedLine = 1.5.dp
private val PlannedDash = 3.dp
private val PlannedGap = 2.dp

private const val ICON_PER_CELL = 0.62f
private const val PLANT_CIRCLE_PER_CELL = 0.92f
private const val PLANTED_WASH_SHARE = 0.55f
private const val CLEAR_CIRCLE_PER_ICON = 1.3f
private const val SEED_DOT_ALPHA = 0.3f
private const val MAX_SEEDS = 300
private const val LABEL_ALPHA = 0.92f
private const val CALYX_PART = 0.4f
private const val CALYX_PER_AREA = 0.6f

/** What drawing one planting needs, worked out when plantings change instead of on every frame. */
class PlantingLook(
    val id: Long,
    val cropName: String,
    val variety: String?,
    val art: CropArt?,
    val letter: String,
    val isPlanned: Boolean,
    val sowing: Sowing,
    val plantCount: Int,
) {
    constructor(planting: Planting, today: LocalDate) : this(
        id = planting.id,
        cropName = planting.cropName,
        variety = planting.variety,
        art = CropArt.forName(planting.cropName),
        letter = sealLetter(planting.cropName),
        isPlanned = planting.isPlanned(today),
        sowing = planting.sowing,
        plantCount = planting.plantCount ?: 1,
    )
}

/** The colors and text styles planting art is drawn with. */
class PlantingPaint(
    val soil: Color,
    val sealWash: Color,
    val calyx: Color,
    val labelText: Color,
    val varietyText: Color,
    val textMeasurer: TextMeasurer,
    val sealStyle: TextStyle,
    val labelStyle: TextStyle,
)

/**
 * Draws a planting's [look] filling the [size] rectangle at [topLeft]. A sown planting is the crop's wash with
 * seed dots and its icon in a clear circle; a planted one is a pale wash with a circle and icon per plant; a planned
 * one is dashed on soil. A label with the crop and variety sits top left when it fits.
 */
fun DrawScope.drawPlanting(look: PlantingLook, topLeft: Offset, size: Size, paint: PlantingPaint) {
    val inset = AreaInset.toPx()
    val rect = Rect(topLeft, size).deflate(min(inset, min(size.width, size.height) / 4))
    if (rect.width <= 0f || rect.height <= 0f) return
    val corner = CornerRadius(min(AreaCorner.toPx(), rect.minDimension / 4))
    val wash = look.art?.wash ?: paint.sealWash
    val base = when {
        look.isPlanned -> paint.soil
        look.sowing == Sowing.Sown -> wash
        else -> lerp(Color.White, wash, PLANTED_WASH_SHARE)
    }
    drawRoundRect(base, rect.topLeft, rect.size, corner)
    when {
        look.isPlanned -> drawPlannedArea(look, rect, corner, paint)
        look.sowing == Sowing.Sown -> drawSown(look, rect, wash, paint)
        else -> drawPlants(look, rect, wash, paint)
    }
    drawLabel(look, rect, base, corner, paint)
}

/** A crop going in: the area is soil, the calyx pops onto it, then the crop fills in from the bottom up. */
fun DrawScope.drawArrivingPlanting(
    look: PlantingLook,
    topLeft: Offset,
    size: Size,
    paint: PlantingPaint,
    progress: Float,
    isReduced: Boolean,
) {
    val rect = Rect(topLeft, size)
    val corner = CornerRadius(min(AreaCorner.toPx(), rect.minDimension / 4))
    drawRoundRect(paint.soil, rect.topLeft, rect.size, corner)
    if (isReduced) {
        drawPlanting(look, topLeft, size, paint)
        drawRoundRect(paint.soil, rect.topLeft, rect.size, corner, alpha = 1f - progress)
        return
    }
    val filled = ((progress - CALYX_PART) / (1 - CALYX_PART)).coerceAtLeast(0f)
    clipRect(rect.left, rect.top + rect.height * (1 - filled), rect.right, rect.bottom) {
        drawPlanting(look, topLeft, size, paint)
    }
    val side = rect.minDimension * CALYX_PER_AREA * (progress / CALYX_PART).coerceAtMost(1f)
    drawCalyx(rect.center - Offset(side / 2, side / 2), side, paint.calyx.copy(alpha = 1f - filled))
}

private fun DrawScope.drawSown(look: PlantingLook, rect: Rect, wash: Color, paint: PlantingPaint) {
    val icon = min(ICON_PER_CELL * rect.minDimension, MaxIcon.toPx())
    val clearRadius = min(icon * CLEAR_CIRCLE_PER_ICON / 2, rect.minDimension / 2)
    val spacing = SeedSpacing.toPx()
    val dots = min(MAX_SEEDS.toFloat(), rect.width * rect.height / (spacing * spacing)).toInt()
    val radius = max(1f, spacing / 8)
    val dotColor = CropPalette.Line.copy(alpha = SEED_DOT_ALPHA)
    for (index in 0 until dots) {
        val at = Offset(
            rect.left + radius + (rect.width - 2 * radius) * unit(look.id, index, 1),
            rect.top + radius + (rect.height - 2 * radius) * unit(look.id, index, 2),
        )
        if ((at - rect.center).getDistance() > clearRadius + radius) drawCircle(dotColor, radius, at)
    }
    drawCircle(lerp(Color.White, wash, PLANTED_WASH_SHARE), clearRadius, rect.center)
    drawIcon(look, rect.center, icon, paint)
}

private fun DrawScope.drawPlants(look: PlantingLook, rect: Rect, wash: Color, paint: PlantingPaint) {
    val layout = PlantLayout.of(look.plantCount, rect.width, rect.height)
    if (layout.cell < DotsBelowCell.toPx()) {
        val dot = CropPalette.Line.copy(alpha = SEED_DOT_ALPHA * 2)
        val radius = max(1f, layout.cell * 0.3f)
        for (center in layout.centers) drawCircle(dot, radius, rect.topLeft + Offset(center.x, center.y))
        drawIcon(look, rect.center, min(ICON_PER_CELL * rect.minDimension, MaxIcon.toPx()), paint)
        return
    }
    val icon = min(ICON_PER_CELL * layout.cell, MaxIcon.toPx())
    for (center in layout.centers) {
        val at = rect.topLeft + Offset(center.x, center.y)
        drawCircle(wash, layout.cell / 2 * PLANT_CIRCLE_PER_CELL, at)
        drawIcon(look, at, icon, paint)
    }
}

private fun DrawScope.drawPlannedArea(look: PlantingLook, rect: Rect, corner: CornerRadius, paint: PlantingPaint) {
    val width = PlannedLine.toPx()
    val dashes = floatArrayOf(PlannedDash.toPx(), PlannedGap.toPx())
    drawRoundRect(
        color = CropPalette.Line,
        topLeft = rect.topLeft + Offset(width, width),
        size = Size(rect.width - 2 * width, rect.height - 2 * width),
        cornerRadius = corner,
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(dashes)),
    )
    val icon = min(ICON_PER_CELL * rect.minDimension, MaxIcon.toPx())
    drawIcon(look, rect.center, icon, paint)
}

private fun DrawScope.drawIcon(look: PlantingLook, center: Offset, side: Float, paint: PlantingPaint) {
    if (side < 1f) return
    val topLeft = center - Offset(side / 2, side / 2)
    val showDetail = side >= DetailMinIcon.toPx()
    if (look.art != null) {
        drawCrop(look.art, topLeft, side, look.isPlanned, showDetail)
    } else {
        drawSeal(look.letter, topLeft, side, look.isPlanned, showDetail, paint.textMeasurer, paint.sealStyle)
    }
}

private fun DrawScope.drawLabel(
    look: PlantingLook,
    rect: Rect,
    base: Color,
    corner: CornerRadius,
    paint: PlantingPaint,
) {
    val padding = LabelPadding.toPx()
    val full = labelText(look, paint, withVariety = true)
    val cropOnly = labelText(look, paint, withVariety = false)
    val fullLayout = paint.textMeasurer.measure(full, paint.labelStyle, maxLines = 1)
    val cropLayout = paint.textMeasurer.measure(cropOnly, paint.labelStyle, maxLines = 1)
    val choice = LabelFit.choose(
        areaWidth = rect.width,
        areaHeight = rect.height,
        padding = padding,
        lineHeight = fullLayout.size.height.toFloat(),
        fullWidth = fullLayout.size.width.toFloat(),
        cropWidth = cropLayout.size.width.toFloat(),
    )
    val layout = when (choice) {
        LabelChoice.CropAndVariety -> fullLayout
        LabelChoice.CropOnly -> cropLayout
        LabelChoice.None -> return
    }
    val strip = Rect(
        rect.topLeft + Offset(padding / 2, padding / 2),
        Size(layout.size.width + padding, layout.size.height + padding / 2),
    )
    drawRoundRect(base.copy(alpha = LABEL_ALPHA), strip.topLeft, strip.size, corner)
    drawText(layout, topLeft = rect.topLeft + Offset(padding, padding))
}

private fun labelText(look: PlantingLook, paint: PlantingPaint, withVariety: Boolean): AnnotatedString =
    buildAnnotatedString {
        withStyle(SpanStyle(color = paint.labelText, fontWeight = FontWeight.Medium)) { append(look.cropName) }
        val variety = look.variety
        if (withVariety && variety != null) {
            withStyle(SpanStyle(color = paint.varietyText, fontWeight = FontWeight.Normal)) { append(" $variety") }
        }
    }

/** A repeatable pseudo-random number from 0 to 1, so a planting's seed dots stay where they are drawn. */
private fun unit(seed: Long, index: Int, salt: Int): Float {
    var x = seed * 0x9E3779B1L + index * 0x85EBCA6BL + salt * 0xC2B2AE35L
    x = x xor (x ushr 15)
    x *= 0x2C1B3C6DL
    x = x xor (x ushr 12)
    x *= 0x297A2D39L
    x = x xor (x ushr 15)
    return (x and 0xFFFF) / 65535f
}

/** The paint for [drawPlanting] in the app's theme, with text layouts cached so panning never re-measures. */
@Composable
fun rememberPlantingPaint(): PlantingPaint {
    val textMeasurer = rememberTextMeasurer(cacheSize = TEXT_CACHE_SIZE)
    val colors = GardenTheme.colors
    val sealWash = MaterialTheme.colorScheme.surfaceContainer
    val labelText = MaterialTheme.colorScheme.onSurface
    val varietyText = MaterialTheme.colorScheme.onSurfaceVariant
    val sealStyle = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
    val labelStyle = MaterialTheme.typography.labelSmall
    return remember(colors, sealWash, labelText, varietyText, textMeasurer, sealStyle, labelStyle) {
        PlantingPaint(colors.soil, sealWash, colors.calyx, labelText, varietyText, textMeasurer, sealStyle, labelStyle)
    }
}

/** Enough cached text layouts for the seal letters and a few labels. */
private const val TEXT_CACHE_SIZE = 64
