package com.gardeningapp.ui.harvests

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// A port of `FX.pop` in the design source's `fx.js`, with the landing spots stretched to the stage's width.

private const val COUNT = 11
private const val GRAVITY = 1500.0

/** Half the diagonal of a square with sides of 1, so a turned drawing has wholly passed an edge. */
private const val REACH = 0.71

/** Landing spots run across the whole screen, whichever corner the bed is in. */
private val Lanes = listOf(5, 0, 8, 3, 10, 1, 6, 9, 2, 7, 4)

/** A handful of the crop popping up out of its own planting and falling back past the beds, off the layer. */
fun popScene(stage: Stage): Scene {
    val random = designRandom(41)
    var end = 0.0
    val sprites = List(COUNT) { i ->
        val go = i * 0.03
        val landingX = (18 + Lanes[i] * 35.4) * stage.width / DESIGN_WIDTH
        val height = max(60.0, min(230.0, stage.y - 70)) * (0.7 + random() * 0.55)
        val up = -sqrt(2 * GRAVITY * height)
        val fall = sqrt(2 * (height + 200) / GRAVITY) - up / GRAVITY
        val across = (landingX - stage.x) / fall
        val size = 64 + random() * 26
        val spin = (random() - 0.5) * 420
        val tilt = (random() - 0.5) * 60
        val below = stage.height + size * REACH - stage.y
        end = max(end, go + (sqrt(max(0.0, up * up + 2 * GRAVITY * below)) - up) / GRAVITY)
        Sprite(SceneDrawing.Crop(0), size) { t ->
            val u = t - go
            if (u < 0) {
                Pose(stage.x, stage.y, 0.1, 0.0, 0.0, 0.0)
            } else {
                Pose(
                    x = stage.x + across * u,
                    y = stage.y + up * u + GRAVITY * u * u / 2,
                    scale = mix(0.25, 1.0, easeOutBack(progress(u, 0.0, 0.3), 1.8)),
                    degrees = tilt + spin * u,
                    alpha = 1.0,
                    squash = 0.0,
                )
            }
        }
    }
    return Scene(sprites, end)
}
