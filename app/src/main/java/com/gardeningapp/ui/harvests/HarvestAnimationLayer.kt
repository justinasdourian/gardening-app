package com.gardeningapp.ui.harvests

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.CelebratedCrop
import com.gardeningapp.data.HarvestCelebration
import com.gardeningapp.data.HarvestPlay
import com.gardeningapp.ui.components.CropDrawings
import com.gardeningapp.ui.components.rememberIsReducedMotion
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.math.ceil
import kotlin.math.min

/** The basket needs this much room above the message, in dp. With less, the whole scene shrinks to fit. */
private const val BASKET_ROOM = 260f

/** Where the message's top is taken to be until one has shown, in dp up from the layer's bottom. */
private val DefaultMessageRoom = 80.dp

/** The largest a crop gets in a basket and in a pop, in dp, which its bitmap is drawn for. */
private const val BASKET_CROP = 55.1f
private const val POP_CROP = 90f
private const val BASKET_SIDE = 190f

private const val NANOS_PER_SECOND = 1_000_000_000.0

/**
 * Plays [animation] over whatever is under it, taking no touches and saying nothing to screen readers. [originIn]
 * gives the planting's center on a layer of a size, in pixels, or null when it isn't there to be seen; [anchor]
 * says where the message is. [onFinish] is told when it is over, and also when the layer leaves the screen, so it
 * never plays twice.
 */
@Composable
fun HarvestAnimationLayer(
    animation: HarvestAnimation?,
    anchor: AnimationAnchor,
    onFinish: (Long) -> Unit,
    modifier: Modifier = Modifier,
    originIn: (Size) -> Offset? = { null },
) {
    if (animation == null) return
    val currentOnFinish by rememberUpdatedState(onFinish)
    val isReduced = rememberIsReducedMotion()
    DisposableEffect(animation.id) { onDispose { currentOnFinish(animation.id) } }
    if (isReduced) {
        LaunchedEffect(animation.id) { currentOnFinish(animation.id) }
        return
    }
    PlayingLayer(animation, anchor, { currentOnFinish(animation.id) }, originIn, modifier)
}

@Composable
private fun PlayingLayer(
    animation: HarvestAnimation,
    anchor: AnimationAnchor,
    onEnd: () -> Unit,
    originIn: (Size) -> Offset?,
    modifier: Modifier = Modifier,
) {
    val painter = rememberSpritePainter()
    val density = LocalDensity.current
    val player = remember(animation.id) { ScenePlayer(animation.celebration, density.density) }
    var layerTop by remember { mutableFloatStateOf(0f) }
    var layerSize by remember { mutableStateOf(Size.Zero) }
    var seconds by remember(animation.id) { mutableStateOf<Double?>(null) }
    val currentOnEnd by rememberUpdatedState(onEnd)
    val currentOriginIn by rememberUpdatedState(originIn)
    val room = with(density) { DefaultMessageRoom.toPx() }
    LaunchedEffect(animation.id) {
        // Drawn before the clock starts, so a slow phone doesn't skip the beginning.
        player.paint(painter)
        withFrameNanos { }
        val start = withFrameNanos { it }
        var elapsed = 0.0
        while (elapsed < player.end) {
            seconds = elapsed
            elapsed = (withFrameNanos { it } - start) / NANOS_PER_SECOND
        }
        currentOnEnd()
    }
    Canvas(
        modifier = modifier.fillMaxSize().onGloballyPositioned {
            layerTop = it.positionInWindow().y
            layerSize = Size(it.size.width.toFloat(), it.size.height.toFloat())
        },
    ) {
        val t = seconds ?: return@Canvas
        val top = anchor.messageTop
        val edge = if (top.isNaN()) size.height - room else top - layerTop
        val origin = player.origin ?: (currentOriginIn(layerSize) ?: Offset(size.width / 2, size.height * 2 / 3))
            .also { player.origin = it }
        with(player) { draw(t, origin, edge) }
    }
}

@Composable
private fun rememberSpritePainter(): SpritePainter {
    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val textMeasurer = rememberTextMeasurer()
    val letterStyle = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
    return remember(context, density, layoutDirection, textMeasurer, letterStyle) {
        SpritePainter(density, layoutDirection, CropDrawings.get(context), textMeasurer, letterStyle)
    }
}

/** One animation's bitmaps and layout. [density] is pixels per dp. */
private class ScenePlayer(private val celebration: HarvestCelebration, private val density: Float) {
    private val images = mutableMapOf<SceneDrawing, SpriteImage>()
    private var stage: Stage? = null
    private var scene: Scene = sceneOn(Stage(0.0, 0.0, BASKET_ROOM.toDouble(), DESIGN_WIDTH, BASKET_ROOM.toDouble()))

    /** Where the crops start, in pixels, set once the layer knows its size. */
    var origin: Offset? = null

    val end: Double get() = scene.end

    fun paint(painter: SpritePainter) {
        val isBasket = celebration.play is HarvestPlay.Basket
        val cropSide = ceil((if (isBasket) BASKET_CROP else POP_CROP) * density).toInt()
        val byCrop = mutableMapOf<CelebratedCrop, SpriteImage>()
        celebration.crops.forEachIndexed { i, crop ->
            images[SceneDrawing.Crop(i)] = byCrop.getOrPut(crop) { painter.crop(crop, cropSide) }
        }
        if (isBasket) {
            val side = ceil(BASKET_SIDE * density).toInt()
            images[SceneDrawing.Handle] = painter.handle(side)
            images[SceneDrawing.Front] = painter.front(side)
        }
    }

    fun DrawScope.draw(seconds: Double, origin: Offset, edge: Float) {
        val fit = min(1f, edge / density / BASKET_ROOM).coerceAtLeast(0.1f)
        val unit = density * fit
        val next = Stage(
            x = (origin.x / unit).toDouble(),
            y = (origin.y / unit).toDouble(),
            edge = (edge / unit).toDouble(),
            width = (size.width / unit).toDouble(),
            height = (size.height / unit).toDouble(),
        )
        if (next != stage) {
            stage = next
            scene = sceneOn(next)
        }
        for (sprite in scene.sprites) {
            val pose = sprite.at(seconds)
            val image = images[sprite.drawing] ?: continue
            if (pose.alpha > 0) draw(image, pose, (sprite.size * unit).toFloat(), unit)
        }
    }

    private fun DrawScope.draw(sprite: SpriteImage, pose: Pose, side: Float, unit: Float) {
        val scale = side / sprite.side * pose.scale.toFloat()
        val squash = pose.squash.toFloat()
        withTransform({
            translate((pose.x * unit).toFloat(), (pose.y * unit).toFloat())
            rotate(pose.degrees.toFloat(), Offset.Zero)
            scale(scale * (1 + squash), scale * (1 - squash), Offset.Zero)
        }) {
            drawImage(sprite.image, Offset(-sprite.image.width / 2f, -sprite.image.height / 2f), pose.alpha.toFloat())
        }
    }

    private fun sceneOn(stage: Stage): Scene = when (val play = celebration.play) {
        is HarvestPlay.Basket -> basketScene(stage, play.number)
        is HarvestPlay.Pop -> popScene(stage)
    }
}

private fun previewAnimation(play: HarvestPlay) = HarvestAnimation(
    id = 1,
    celebration = HarvestCelebration(
        play,
        List((play as? HarvestPlay.Basket)?.number ?: 1) {
            CelebratedCrop(
                if (it % 2 ==
                    0
                ) {
                    "Tomato"
                } else {
                    "Lantana"
                },
                null,
            )
        },
    ),
    bedId = 1,
    area = BedArea.foot(0, 0),
)

// A preview doesn't run the clock, so these show an empty layer until played in interactive mode.
@Preview(widthDp = 390, heightDp = 640)
@Composable
private fun FirstBasketPreview() {
    GardenTheme { HarvestAnimationLayer(previewAnimation(HarvestPlay.Basket(1)), AnimationAnchor(), {}) }
}

@Preview(widthDp = 390, heightDp = 640)
@Composable
private fun SixthBasketPreview() {
    GardenTheme { HarvestAnimationLayer(previewAnimation(HarvestPlay.Basket(6)), AnimationAnchor(), {}) }
}

@Preview(widthDp = 390, heightDp = 640)
@Composable
private fun FullBasketPreview() {
    GardenTheme { HarvestAnimationLayer(previewAnimation(HarvestPlay.Basket(10)), AnimationAnchor(), {}) }
}

@Preview(widthDp = 390, heightDp = 640)
@Composable
private fun PopPreview() {
    GardenTheme { HarvestAnimationLayer(previewAnimation(HarvestPlay.Pop(1)), AnimationAnchor(), {}) }
}
