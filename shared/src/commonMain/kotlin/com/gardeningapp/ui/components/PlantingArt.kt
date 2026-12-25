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
import androidx.compose.ui.text.TextLayoutResult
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
import com.gardeningapp.ui.theme.CropPalette
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.math.max
import kotlin.math.min
import kotlinx.datetime.LocalDate

private val AreaInset = 1.dp
private val AreaCorner = 3.dp
private val DotsBelowCell = 18.dp
private val DetailMinIcon = 28.dp
private val LabelPadding = 4.dp

/** What a second line of label leaves free: the label's padding and the smallest icon under it. */
private val LabelStackRoom = LabelPadding * 2 + PlantIconSize.SMALLEST_LABELED_DP.dp
private val PlannedLine = 1.5.dp
private val PlannedDash = 3.dp
private val PlannedGap = 2.dp
private val BasketMinSide = 14.dp
private val BasketMaxSide = 22.dp

/** The narrowest area, on either side, that draws a harvest basket. */
private val BasketMinArea = 16.dp
private val BasketInLineEnd = 2.dp
private val BasketCorner = 3.dp
private val BasketUnlabeled = 2.dp

private const val PLANT_CIRCLE_PER_CELL = 0.92f
private const val PLANTED_WASH_SHARE = 0.55f
private const val CLEAR_CIRCLE_PER_ICON = 1.3f
private const val SEED_DOT_ALPHA = 0.3f
private const val CALYX_PART = 0.4f
private const val CALYX_PER_AREA = 0.6f
private const val BASKET_PER_FOOT = 0.3f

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
    val isHarvesting: Boolean = false,
) {
    constructor(planting: Planting, drawings: CropDrawings) : this(
        id = planting.id,
        cropName = planting.cropName,
        variety = planting.variety,
        art = drawings.find(planting.cropName, planting.variety),
        letter = sealLetter(planting.cropName),
        isPlanned = planting.isPlanned,
        sowing = planting.sowing,
        plantCount = planting.plantCount ?: 1,
        isHarvesting = !planting.isPlanned && planting.harvestStartedDate != null,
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
 * Draws a planting's [look] filling the [size] rectangle at [topLeft]. The label goes top left on a strip of the
 * ground, and the plants are laid out below it. A sown planting is the crop's wash with the seed dots of [ground] and
 * its icon in a clear circle; a planted one is a pale wash with a circle and icon per plant; a planned one is dashed on
 * soil. One she's harvesting has a basket, sized for a map drawn at [foot] pixels per foot. Only what is inside
 * [visible] needs drawing.
 */
fun DrawScope.drawPlanting(
    look: PlantingLook,
    topLeft: Offset,
    size: Size,
    paint: PlantingPaint,
    foot: Float,
    ground: SownGround? = null,
    visible: Rect = Rect(topLeft, size),
) {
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
    val basket = basketSide(look, rect, foot)
    val label = measureLabel(look, rect, paint, basket)
    val body = when {
        label != null -> rect.copy(top = min(rect.bottom, rect.top + label.height))
        basket > 0f && look.plantCount > 1 -> besideBasket(rect, basket)
        else -> rect
    }
    if (look.sowing == Sowing.Sown) {
        val dots = ground.takeUnless { look.isPlanned }
        val onScreen = dots?.let { SeedDotsOn(it, Rect(topLeft, size), visible) }
        drawSown(look, body, label != null, wash, paint, onScreen)
    } else {
        drawPlants(look, body, label != null, wash, paint, visible)
    }
    label?.draw(this, base, corner)
    if (basket > 0f) drawBasket(basketSpot(rect, label, basket), basket)
    // Over the label's strip, which would otherwise hide the outline's top.
    if (look.isPlanned) drawPlannedOutline(rect, corner)
}

/** The side of the planting's basket, or 0 when it has none or is too small for one. */
private fun DrawScope.basketSide(look: PlantingLook, rect: Rect, foot: Float): Float {
    if (!look.isHarvesting || rect.minDimension < BasketMinArea.toPx()) return 0f
    val side = (foot * BASKET_PER_FOOT).coerceIn(BasketMinSide.toPx(), BasketMaxSide.toPx())
    return min(side, rect.minDimension - 2 * BasketUnlabeled.toPx())
}

/** What an unlabeled planting leaves its plants: [rect] without the basket's end of its longer side. */
private fun DrawScope.besideBasket(rect: Rect, side: Float): Rect {
    val taken = side + BasketUnlabeled.toPx()
    return if (rect.width >= rect.height) rect.copy(right = rect.right - taken) else rect.copy(top = rect.top + taken)
}

/** At the end of the label's first line, or a corner when the crop's name needs that room or there is no label. */
private fun DrawScope.basketSpot(rect: Rect, label: MeasuredLabel?, side: Float): Offset = when {
    label == null -> Offset(rect.right - BasketUnlabeled.toPx() - side, rect.top + BasketUnlabeled.toPx())

    label.hasMarkRoom -> Offset(
        rect.right - BasketInLineEnd.toPx() - side,
        max(rect.top, rect.top + label.verticalPadding + (label.firstLineHeight - side) / 2),
    )

    else -> Offset(rect.right - BasketCorner.toPx() - side, rect.bottom - BasketCorner.toPx() - side)
}

/** A crop going in: the area is soil, the calyx pops onto it, then the crop fills in from the bottom up. */
fun DrawScope.drawArrivingPlanting(
    look: PlantingLook,
    topLeft: Offset,
    size: Size,
    paint: PlantingPaint,
    foot: Float,
    progress: Float,
    isReduced: Boolean,
    ground: SownGround? = null,
    visible: Rect = Rect(topLeft, size),
) {
    val rect = Rect(topLeft, size)
    val corner = CornerRadius(min(AreaCorner.toPx(), rect.minDimension / 4))
    drawRoundRect(paint.soil, rect.topLeft, rect.size, corner)
    if (isReduced) {
        drawPlanting(look, topLeft, size, paint, foot, ground, visible)
        drawRoundRect(paint.soil, rect.topLeft, rect.size, corner, alpha = 1f - progress)
        return
    }
    val filled = ((progress - CALYX_PART) / (1 - CALYX_PART)).coerceAtLeast(0f)
    clipRect(rect.left, rect.top + rect.height * (1 - filled), rect.right, rect.bottom) {
        drawPlanting(look, topLeft, size, paint, foot, ground, visible)
    }
    val side = rect.minDimension * CALYX_PER_AREA * (progress / CALYX_PART).coerceAtMost(1f)
    drawCalyx(rect.center - Offset(side / 2, side / 2), side, paint.calyx.copy(alpha = 1f - filled))
}

/** The seed dots to draw under a sown planting: the [ground], where it fills the screen, and what is on screen. */
private class SeedDotsOn(val ground: SownGround, val rect: Rect, val visible: Rect)

private fun DrawScope.drawSown(
    look: PlantingLook,
    rect: Rect,
    hasLabel: Boolean,
    wash: Color,
    paint: PlantingPaint,
    dots: SeedDotsOn?,
) {
    val icon = PlantIconSize.sown(rect.minDimension, hasLabel, density)
    val clearRadius = min(icon * CLEAR_CIRCLE_PER_ICON / 2, rect.minDimension / 2)
    // Clipped to the body, so no dot shows around the label.
    dots?.let {
        clipRect(rect.left, rect.top, rect.right, rect.bottom) {
            drawSeedDots(it.ground, it.rect, it.visible) { at -> (at - rect.center).getDistance() > clearRadius }
        }
    }
    if (icon == 0f) return
    if (!look.isPlanned) drawCircle(lerp(Color.White, wash, PLANTED_WASH_SHARE), clearRadius, rect.center)
    drawIcon(look, rect.center, icon, paint)
}

private fun DrawScope.drawPlants(
    look: PlantingLook,
    rect: Rect,
    hasLabel: Boolean,
    wash: Color,
    paint: PlantingPaint,
    visible: Rect,
) {
    // Under a label, plants with no room for even the smallest icon are left out, dots and all.
    val smallest = if (hasLabel) PlantIconSize.SMALLEST_LABELED_DP.dp.toPx() else 0f
    if (rect.height <= 0f || rect.minDimension < smallest) return
    val layout = PlantLayout.of(look.plantCount, rect.width, rect.height)
    if (layout.cell < DotsBelowCell.toPx() && look.plantCount > PlantIconSize.MOST_ALWAYS_EACH) {
        val dot = CropPalette.Line.copy(alpha = SEED_DOT_ALPHA * 2)
        val radius = max(1f, layout.cell * 0.3f)
        // The icon takes the place of the plant nearest the middle, and clears the dots around it.
        val middle = layout.middleIndex(rect.width, rect.height)
        val icon = PlantIconSize.amongDots(rect.minDimension, hasLabel, density)
        val spot = iconSpot(rect, layout.centers[middle], icon)
        val iconCenter = PlantCenter(spot.x - rect.left, spot.y - rect.top)
        for (center in layout.clearOf(iconCenter, icon * CLEAR_CIRCLE_PER_ICON / 2 + radius)) {
            drawCircle(dot, radius, rect.topLeft + Offset(center.x, center.y))
        }
        drawIcon(look, spot, icon, paint)
        return
    }
    val icon = PlantIconSize.each(layout.cell, hasLabel, density)
    for (center in layout.centers) {
        val at = rect.topLeft + Offset(center.x, center.y)
        // A drawing can have dozens of shapes, so plants off screen are skipped.
        if (!visible.overlaps(Rect(at, max(icon, layout.cell) / 2))) continue
        if (!look.isPlanned && icon > 0f) drawCircle(wash, layout.cell / 2 * PLANT_CIRCLE_PER_CELL, at)
        drawIcon(look, at, icon, paint)
    }
}

/** Where the icon [side] across goes for the plant at [spot]: there, nudged in where it would leave [rect]. */
private fun iconSpot(rect: Rect, spot: PlantCenter, side: Float): Offset {
    // Not coerceIn: for an icon as wide as the area, rounding can put its low limit just past its high one.
    fun within(at: Float, from: Float, to: Float) =
        if (to - from < side) (from + to) / 2 else at.coerceAtLeast(from + side / 2).coerceAtMost(to - side / 2)
    return Offset(
        within(rect.left + spot.x, rect.left, rect.right),
        within(rect.top + spot.y, rect.top, rect.bottom),
    )
}

private fun DrawScope.drawPlannedOutline(rect: Rect, corner: CornerRadius) {
    val width = PlannedLine.toPx()
    val dashes = floatArrayOf(PlannedDash.toPx(), PlannedGap.toPx())
    drawRoundRect(
        color = CropPalette.Line,
        topLeft = rect.topLeft + Offset(width, width),
        size = Size(max(0f, rect.width - 2 * width), max(0f, rect.height - 2 * width)),
        cornerRadius = corner,
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(dashes)),
    )
}

private fun DrawScope.drawIcon(look: PlantingLook, center: Offset, side: Float, paint: PlantingPaint) {
    if (side < 1f) return
    val topLeft = center - Offset(side / 2, side / 2)
    val showDetail = side >= DetailMinIcon.toPx()
    if (look.art != null) {
        drawCachedCrop(look.art, topLeft, side, look.isPlanned, showDetail, paint.soil)
    } else {
        drawSeal(look.letter, topLeft, side, look.isPlanned, showDetail, paint.textMeasurer, paint.sealStyle)
    }
}

/** A label measured for an area: its lines and the height of the strip they take from the top. */
private class MeasuredLabel(
    val rect: Rect,
    val lines: List<TextLayoutResult>,
    private val padding: Float,
    val verticalPadding: Float,
    /** Whether the first line leaves room for the basket after it. */
    val hasMarkRoom: Boolean,
) {
    val firstLineHeight: Float = lines.first().size.height.toFloat()
    val height: Float = lines.sumOf { it.size.height } + 2 * verticalPadding

    fun draw(scope: DrawScope, base: Color, corner: CornerRadius) {
        with(scope) {
            drawRoundRect(base, rect.topLeft, Size(rect.width, min(rect.height, height)), corner)
            var top = rect.top + verticalPadding
            for (line in lines) {
                drawText(line, topLeft = Offset(rect.left + padding, top))
                top += line.size.height
            }
        }
    }
}

/** The label that fits [rect], measured, or null for none. */
private fun DrawScope.measureLabel(
    look: PlantingLook,
    rect: Rect,
    paint: PlantingPaint,
    markWidth: Float,
): MeasuredLabel? {
    val padding = LabelPadding.toPx()
    fun measure(text: AnnotatedString) = paint.textMeasurer.measure(text, paint.labelStyle, maxLines = 1)
    val crop = measure(labelText(paint, look.cropName, variety = null))
    val choice = LabelFit.choose(
        areaWidth = rect.width,
        areaHeight = rect.height,
        padding = padding,
        lineHeight = crop.size.height.toFloat(),
        stackRoom = LabelStackRoom.toPx(),
        cropWidth = crop.size.width.toFloat(),
        variety = look.variety,
        joinedWidth = { measure(labelText(paint, look.cropName, it)).size.width.toFloat() },
        varietyWidth = { measure(labelText(paint, crop = null, it)).size.width.toFloat() },
        markWidth = markWidth,
    )
    val lines = when (choice) {
        LabelLayout.None -> return null
        is LabelLayout.OneLine -> listOf(measure(labelText(paint, look.cropName, choice.variety)))
        is LabelLayout.Stacked -> listOf(crop, measure(labelText(paint, crop = null, choice.variety)))
    }
    val hasMarkRoom = crop.size.width + markWidth <= rect.width - 2 * padding
    val spare = (rect.height - lines.sumOf { it.size.height }) / 2
    return MeasuredLabel(rect, lines, padding, spare.coerceIn(0f, padding), hasMarkRoom)
}

private fun labelText(paint: PlantingPaint, crop: String?, variety: String?): AnnotatedString = buildAnnotatedString {
    crop?.let { withStyle(SpanStyle(color = paint.labelText, fontWeight = FontWeight.Medium)) { append(it) } }
    if (variety != null) {
        withStyle(SpanStyle(color = paint.varietyText, fontWeight = FontWeight.Normal)) {
            append(if (crop == null) variety else " $variety")
        }
    }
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
    val labelStyle = MaterialTheme.typography.bodySmall
    return remember(colors, sealWash, labelText, varietyText, textMeasurer, sealStyle, labelStyle) {
        PlantingPaint(colors.soil, sealWash, colors.calyx, labelText, varietyText, textMeasurer, sealStyle, labelStyle)
    }
}

/** Enough cached text layouts for the seal letters and a few labels. */
private const val TEXT_CACHE_SIZE = 64
