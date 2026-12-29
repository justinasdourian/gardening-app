package com.gardeningapp.data.scan

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A photo 200 wide and 100 tall. */
private const val WIDTH = 200
private const val HEIGHT = 100

class VisionLineTest {
    private fun quad(topLeft: UnitPoint, topRight: UnitPoint, bottomRight: UnitPoint, bottomLeft: UnitPoint) =
        UnitQuad(topLeft, topRight, bottomRight, bottomLeft)

    /** Flat text across the middle of the turned photo, from a quarter of the way in to three quarters. */
    private val flat = quad(UnitPoint(0.25, 0.6), UnitPoint(0.75, 0.6), UnitPoint(0.75, 0.4), UnitPoint(0.25, 0.4))

    private fun assertAngle(expected: Float, line: OcrLine) =
        assertTrue(abs(line.angle - expected) < 0.01f, "angle ${line.angle}, wanted $expected")

    @Test
    fun `boxes count down from the top left in pixels`() {
        val line = visionLine("CARROT", flat, WIDTH, HEIGHT, degrees = 0)

        assertEquals(OcrLine("CARROT", 50, 40, 150, 60, line.angle), line)
        assertAngle(0f, line)
    }

    @Test
    fun `a half turn keeps the photo's size`() {
        val line = visionLine("CARROT", flat, WIDTH, HEIGHT, degrees = 180)

        assertEquals(OcrLine("CARROT", 50, 40, 150, 60, line.angle), line)
    }

    @Test
    fun `a quarter turn either way swaps the photo's width and height`() {
        for (degrees in listOf(90, 270)) {
            val line = visionLine("CARROT", flat, WIDTH, HEIGHT, degrees)

            assertEquals(OcrLine("CARROT", 25, 80, 75, 120, line.angle), line, "$degrees")
        }
    }

    @Test
    fun `text reading down the photo is turned a quarter clockwise`() {
        val down = quad(UnitPoint(0.6, 0.75), UnitPoint(0.6, 0.25), UnitPoint(0.5, 0.25), UnitPoint(0.5, 0.75))

        val line = visionLine("2025", down, WIDTH, HEIGHT, degrees = 0)

        assertAngle(90f, line)
        assertEquals(OcrLine("2025", 100, 25, 120, 75, line.angle), line)
    }

    @Test
    fun `text reading up the photo is turned a quarter the other way`() {
        val up = quad(UnitPoint(0.4, 0.25), UnitPoint(0.4, 0.75), UnitPoint(0.5, 0.75), UnitPoint(0.5, 0.25))

        assertAngle(-90f, visionLine("2025", up, WIDTH, HEIGHT, degrees = 0))
    }
}
