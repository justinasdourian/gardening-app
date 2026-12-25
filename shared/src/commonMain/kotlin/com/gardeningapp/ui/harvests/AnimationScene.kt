package com.gardeningapp.ui.harvests

import kotlin.math.pow

/**
 * Where a drawing is at one moment, in dp on the animation layer: its center, its scale, its turn in degrees, its
 * opacity, and how far a landing squashes it (wider and shorter by that fraction).
 */
data class Pose(
    val x: Double,
    val y: Double,
    val scale: Double,
    val degrees: Double,
    val alpha: Double,
    val squash: Double,
)

/** What a sprite shows. [Crop.index] counts into the celebration's crops. */
sealed interface SceneDrawing {
    data object Handle : SceneDrawing

    data object Front : SceneDrawing

    data class Crop(val index: Int) : SceneDrawing
}

/** One drawing of a scene, [size] dp on a side, and where it is [Sprite.at] so many seconds after the start. */
class Sprite(val drawing: SceneDrawing, val size: Double, val at: (Double) -> Pose)

/** Sprites from the back to the front, over after [end] seconds. */
class Scene(val sprites: List<Sprite>, val end: Double)

/**
 * The room a scene plays in, in dp: its [width] and [height], the planting's place ([x], [y]) and the message's top
 * [edge].
 */
data class Stage(val x: Double, val y: Double, val edge: Double, val width: Double, val height: Double)

/** The width the design is drawn at. */
internal const val DESIGN_WIDTH = 390.0

internal fun progress(t: Double, from: Double, to: Double): Double = ((t - from) / (to - from)).coerceIn(0.0, 1.0)

internal fun mix(a: Double, b: Double, p: Double): Double = a + (b - a) * p

internal fun easeOutCubic(p: Double): Double = 1 - (1 - p).pow(3)

/** Eases past the end by [overshoot] and settles back. */
internal fun easeOutBack(p: Double, overshoot: Double): Double =
    1 + (overshoot + 1) * (p - 1).pow(3) + overshoot * (p - 1).pow(2)

/** How hard a landing [from] that fades over [duration] still hits at [t], from 1 to 0. */
internal fun knock(t: Double, from: Double, duration: Double): Double =
    if (t < from || t > from + duration) 0.0 else (1 - (t - from) / duration).pow(2)

/** The prototype's generator, so layouts match the approved design. Each call gives the next number in 0 to 1. */
internal fun designRandom(seed: Long): () -> Double {
    var state = seed
    return {
        state = state * 16_807 % Int.MAX_VALUE
        state.toDouble() / Int.MAX_VALUE
    }
}
