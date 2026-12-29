package com.gardeningapp.ui.harvests

import com.gardeningapp.data.BASKET_SIZE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// A port of `FX.basket` in the design source's `fx.js`. Times are seconds and lengths dp. Its numbers are the
// design's, checked against positions exported from the prototype, so they stay inline where they are used.

private const val BASKET = 190.0
private const val CROP = BASKET * 0.29
private const val JUMPERS = 6
private const val GRAVITY = 2100.0
private const val BOUNCES = 5

/** A spot in the pile: its offset from the basket's center, in basket sides, and its turn. */
private data class Slot(val dx: Double, val dy: Double, val degrees: Double)

private val Slots: List<Slot> = run {
    val random = designRandom(53)
    listOf(5, 5, 4, 4, 3, 2, 1).flatMapIndexed { row, width ->
        List(width) { i ->
            val dx = (i - (width - 1) / 2.0) * 0.158 + if (row % 2 != 0) 0.02 else -0.02
            Slot(dx, -0.19 - row * 0.118, (random() - 0.5) * 74)
        }.sortedBy { abs(it.dx) }
    }
}

/** How many drawings stay in the pile after [harvests] of the basket. */
private fun shown(harvests: Int): Int = if (harvests == 0) 0 else (2 + harvests * 2.2).roundToInt()

/** Which crop each drawing of the pile is, after [harvests] harvests. */
private fun pile(harvests: Int): List<Int> = buildList {
    repeat(harvests) { crop -> while (size < shown(crop + 1)) add(crop) }
}

/** The basket rising with what she picked before, the new crop jumping in, and the tip-over on the tenth. */
fun basketScene(stage: Stage, number: Int): Scene {
    require(number in 1..BASKET_SIZE) { "A basket holds 1 to $BASKET_SIZE, was $number" }
    return BasketMotion(stage, number).scene()
}

private class BasketMotion(private val stage: Stage, private val number: Int) {
    private val random = designRandom(17L + number - 1)
    private val spillLuck = List(23) { random() }
    private val tips = number == BASKET_SIZE
    private val centerX = stage.width / 2
    private val centerY = stage.edge - 0.32 * BASKET + 8
    private val had = pile(number - 1)
    private val fresh = shown(number) - had.size
    private val lastLanding = lands(JUMPERS - 1)
    private val tipTime = lastLanding + 0.5
    private val leaves = if (tips) 3.05 else 1.75

    fun scene(): Scene {
        val basket: (Double) -> Pose = { body(it) }
        val sprites = buildList {
            add(Sprite(SceneDrawing.Handle, BASKET, basket))
            for (i in had.indices.reversed()) {
                add(Sprite(SceneDrawing.Crop(had[i]), CROP) { t -> settled(Slots[i], i, t) })
            }
            repeat(JUMPERS) { add(jumper(it)) }
            add(Sprite(SceneDrawing.Front, BASKET, basket))
        }
        return Scene(sprites, end = leaves + 0.32)
    }

    private fun lands(i: Int): Double = 0.62 + i * 0.085

    private fun slide(t: Double): Double = (1 - easeOutBack(progress(t, 0.0, 0.36), 1.3)) * 330 + drop(t)

    /** How far the basket has dropped away, taking everything that spilled from it. */
    private fun drop(t: Double): Double = progress(t, leaves, leaves + 0.3).pow(2) * 330

    private fun hit(t: Double): Double {
        var hardest = 0.0
        for (i in 0 until JUMPERS) hardest = max(hardest, knock(t, lands(i), 0.26))
        return hardest * 0.075 + if (tips) knock(t, tipTime + 0.02, 0.2) * 0.12 else 0.0
    }

    // When it's full, the basket hops and turns over, then comes down empty.
    private fun hop(t: Double): Double = if (tips) -sin(progress(t, tipTime + 0.1, tipTime + 0.85) * PI) * 120 else 0.0

    private fun turn(t: Double): Double =
        if (tips) 360 * (1 - (1 - progress(t, tipTime + 0.1, tipTime + 0.85)).pow(2)) else 0.0

    private fun body(t: Double) = Pose(centerX, centerY + slide(t) + hop(t), 1.0, turn(t), 1.0, hit(t))

    /** The crop in [slot], the [i]th of the pile: riding the basket, or flying out of it. */
    private fun settled(slot: Slot, i: Int, t: Double): Pose {
        if (tips && t > tipTime + 0.16 + (i % 5) * 0.025) return spilled(slot, i, t)
        val rides = slide(t) + (if (tips && t > tipTime) hop(t) else 0.0) + hit(t) * 60
        return Pose(centerX + slot.dx * BASKET, centerY + slot.dy * BASKET + rides, 1.0, slot.degrees, 1.0, 0.0)
    }

    private fun spilled(slot: Slot, i: Int, t: Double): Pose {
        val u = t - tipTime - 0.16 - (i % 5) * 0.025
        val direction = if (i % 2 != 0) 1 else -1
        val across = direction * (70 + spillLuck[i % spillLuck.size] * 330)
        val floor = stage.edge - 22
        val x = centerX + slot.dx * BASKET + across * u
        var y = centerY + slot.dy * BASKET
        var up = -(420 + spillLuck[(i * 3 + 1) % spillLuck.size] * 480)
        var left = u
        for (bounce in 0 until BOUNCES) {
            val untilFloor = (-up + sqrt(up * up + 2 * GRAVITY * max(0.0, floor - y))) / GRAVITY
            if (left < untilFloor || bounce == BOUNCES - 1) {
                y = min(floor, y + up * left + GRAVITY * left * left / 2)
                break
            }
            left -= untilFloor
            y = floor
            up = -(up + GRAVITY * untilFloor) * 0.42
        }
        return Pose(x, y + drop(t), 1.0, slot.degrees + across * u * 0.9, 1.0, 0.0)
    }

    /** One of the handful that jumps from the planting. Those the pile has no room for vanish inside. */
    private fun jumper(i: Int): Sprite {
        val isKept = i < fresh
        val pileIndex = had.size + i
        val slot = if (isKept) {
            Slots[min(Slots.size - 1, pileIndex)]
        } else {
            Slot(((i * 7) % 5 - 2) * 0.1, -0.1, 20.0)
        }
        val go = lands(i) - 0.5
        val startX = stage.x + (random() - 0.5) * 34
        return Sprite(SceneDrawing.Crop(number - 1), CROP) { t ->
            val p = progress(t, go, go + 0.5)
            when {
                t < go -> Pose(startX, stage.y, 0.1, 0.0, 0.0, 0.0)

                p >= 1 -> if (isKept) {
                    settled(slot, pileIndex, t)
                } else {
                    Pose(centerX, centerY + slide(t), 0.2, 0.0, 0.0, 0.0)
                }

                else -> jumping(slot, startX, go, p, t)
            }
        }
    }

    private fun jumping(slot: Slot, startX: Double, go: Double, p: Double, t: Double): Pose {
        val arc = sin(p * PI) * max(110.0, 200 - (centerY - stage.y) * 0.3)
        return Pose(
            x = mix(startX, centerX + slot.dx * BASKET, p),
            y = mix(stage.y, centerY + slot.dy * BASKET, p) - arc,
            scale = mix(0.4, 1.0, easeOutCubic(progress(t, go, go + 0.3))),
            degrees = mix(-260.0, slot.degrees, p),
            alpha = 1.0,
            squash = 0.0,
        )
    }
}
