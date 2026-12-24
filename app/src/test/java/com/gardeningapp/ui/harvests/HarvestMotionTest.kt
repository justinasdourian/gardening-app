package com.gardeningapp.ui.harvests

import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

/** Positions exported from the prototype, on a layer 390 dp wide. */
class HarvestMotionTest {
    private val stage = Stage(x = 120.0, y = 300.0, edge = 578.0, width = DESIGN_WIDTH, height = 844.0)

    private data class Frame(
        val scene: String,
        val number: Int,
        val seconds: Double,
        val item: Int,
        val drawing: String,
        val size: Double,
        val pose: List<Double>,
    )

    private fun frames(): List<Frame> = javaClass.getResourceAsStream("/harvests/animation-frames.tsv")!!
        .bufferedReader()
        .readLines()
        .drop(1)
        .filter { it.isNotBlank() }
        .map { line ->
            val cells = line.trim().split('\t')
            Frame(
                cells[0],
                cells[1].toInt(),
                cells[2].toDouble(),
                cells[3].toInt(),
                cells[4],
                cells[5].toDouble(),
                cells.drop(6).map { it.toDouble() },
            )
        }

    private fun sceneOf(frame: Frame) = if (frame.scene == "pop") popScene(stage) else basketScene(stage, frame.number)

    private fun nameOf(drawing: SceneDrawing, number: Int) = when (drawing) {
        SceneDrawing.Handle -> "handle"
        SceneDrawing.Front -> "front"
        is SceneDrawing.Crop -> if (drawing.index >= number - 1) "new" else "crop${drawing.index + 1}"
    }

    @Test
    fun `every drawing is where the prototype has it`() {
        val frames = frames()

        for (frame in frames) {
            val sprite = sceneOf(frame).sprites[frame.item]
            val pose = sprite.at(frame.seconds)
            val at = "${frame.scene} ${frame.number} item ${frame.item} at ${frame.seconds}"

            assertEquals(frame.drawing, nameOf(sprite.drawing, frame.number), at)
            assertEquals(frame.size, sprite.size, DP, at)
            val (x, y, scale, degrees, alpha) = frame.pose
            assertEquals(x, pose.x, DP, at)
            assertEquals(y, pose.y, DP, at)
            assertEquals(scale, pose.scale, SMALL, at)
            assertTrue(abs(degrees - pose.degrees) < DP, "$at: turned ${pose.degrees}, not $degrees")
            assertEquals(alpha, pose.alpha, SMALL, at)
            assertEquals(frame.pose[5], pose.squash, SMALL, at)
        }
        assertEquals(746, frames.size)
    }

    @Test
    fun `each scene has the prototype's drawings`() {
        val sizes = frames().filter { it.seconds == 0.0 }.groupBy { it.scene to it.number }.mapValues { it.value.size }

        for ((scene, size) in sizes) {
            val sprites = if (scene.first == "pop") popScene(stage) else basketScene(stage, scene.second)

            assertEquals(size, sprites.sprites.size, scene.toString())
        }
    }

    @Test
    fun `a wider layer centers the basket and spreads the pops`() {
        val wide = stage.copy(width = 780.0)

        val basket = basketScene(wide, 1).sprites.first().at(1.0)
        val narrowPop = popScene(stage).sprites.map { it.at(1.5).x - stage.x }
        val widePop = popScene(wide).sprites.map { it.at(1.5).x - stage.x }

        assertEquals(390.0, basket.x, DP)
        assertTrue(widePop.max() > narrowPop.max() * 1.5)
    }

    @Test
    fun `on a short layer the basket still rests on the message`() {
        val short = stage.copy(edge = 260.0, y = 120.0)

        val resting = basketScene(short, 1).sprites.first().at(1.0)

        assertEquals(260.0 - 0.32 * 190 + 8, resting.y, DP)
    }

    @Test
    fun `a full basket takes every spilled crop off with it`() {
        val scene = basketScene(stage, 10)

        val left = scene.sprites.filter { it.drawing is SceneDrawing.Crop }.map { it.at(scene.end) }

        assertTrue(left.all { it.y > stage.edge + 200 }, "highest at ${left.minOf { it.y }}")
    }

    @Test
    fun `a pop ends once the last crop is past the bottom of a tall layer`() {
        val tall = stage.copy(y = 300.0, edge = 820.0, height = 900.0)
        val scene = popScene(tall)

        fun isPast(sprite: Sprite, t: Double) = sprite.at(t).y - sprite.size / 2 > tall.height

        assertTrue(scene.sprites.all { isPast(it, scene.end) })
        assertTrue(scene.sprites.any { !isPast(it, scene.end - 0.1) })
        assertEquals(2.0, scene.end, 0.15)
    }

    private companion object {
        const val DP = 0.5
        const val SMALL = 0.01
    }
}
