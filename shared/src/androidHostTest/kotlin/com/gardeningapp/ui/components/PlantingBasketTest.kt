package com.gardeningapp.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.gardeningapp.data.Sowing
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

/** At a density of 1, so a dp is a pixel. */
class PlantingBasketTest {
    @Test
    fun `a basket in the corner of a narrow labeled planting covers no plant`() {
        // A strip under its label, with the basket in the bottom right corner.
        val body = Rect(0f, 20f, 90f, 40f)
        val basket = Rect(73f, 23f, 87f, 37f)
        val look = look(Sowing.Planted, plantCount = 3)

        val room = assertNotNull(roomBesideBasket(look, body, basket, hasLabel = true, dp = 1f))

        assertTrue(plantSquares(look, room, hasLabel = true, dp = 1f).isNotEmpty())
        assertTrue(plantSquares(look, room, hasLabel = true, dp = 1f).none { it.overlaps(basket) })
    }

    @Test
    fun `no basket covers a plant, whatever the planting's shape, label or count`() {
        val looks = listOf(1, 2, 3, 12, 60).map { look(Sowing.Planted, it) } + look(Sowing.Sown, plantCount = 1)
        for (width in 16..120 step 4) {
            for (height in 16..120 step 4) {
                val area = Rect(Offset.Zero, Size(width.toFloat(), height.toFloat()))
                val side = minOf(14f, area.minDimension - 4)
                val corners = listOf(
                    Rect(Offset(area.right - side - 2, 2f), Size(side, side)),
                    Rect(Offset(area.right - side - 3, area.bottom - side - 3), Size(side, side)),
                )
                for (look in looks) {
                    for (basket in corners) {
                        for (hasLabel in listOf(false, true)) {
                            val body = if (hasLabel) area.copy(top = minOf(area.bottom, 20f)) else area

                            val room = roomBesideBasket(look, body, basket, hasLabel, dp = 1f) ?: continue

                            val covered = plantSquares(look, room, hasLabel, dp = 1f).filter { it.overlaps(basket) }
                            assertEquals(emptyList(), covered, "${look.plantCount} in $width by $height")
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `a basket that meets no plant leaves them where they were`() {
        val body = Rect(0f, 0f, 120f, 120f)

        val room = roomBesideBasket(look(Sowing.Sown, 1), body, Rect(102f, 2f, 116f, 16f), hasLabel = false, dp = 1f)

        assertEquals(body, room)
    }

    @Test
    fun `a planting too small for both its plant and a basket keeps the plant`() {
        val body = Rect(0f, 0f, 18f, 18f)

        val room = roomBesideBasket(look(Sowing.Planted, 1), body, Rect(2f, 2f, 16f, 16f), hasLabel = false, dp = 1f)

        assertNull(room)
    }

    private fun look(sowing: Sowing, plantCount: Int) = PlantingLook(
        id = 1,
        cropName = "Chives",
        variety = null,
        art = null,
        letter = "C",
        isPlanned = false,
        sowing = sowing,
        plantCount = plantCount,
        isHarvesting = true,
    )
}
