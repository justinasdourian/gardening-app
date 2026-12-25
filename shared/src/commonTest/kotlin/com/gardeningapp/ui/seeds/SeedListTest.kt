package com.gardeningapp.ui.seeds

import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SeedListTest {
    private fun packet(
        id: Long,
        crop: String,
        variety: String? = null,
        year: Int? = null,
        amount: SeedAmount = SeedAmount.Full,
        cropId: Long = crop.hashCode().toLong(),
    ) = SeedPacket(id, cropId, crop, variety, year, amount, seedCount = null, source = null, notes = null)

    private fun SeedList.varieties() = crops.map { crop -> crop.name to crop.packets.map { it.variety } }

    @Test
    fun `packets group by crop and then variety with none last and then newest year first`() {
        val packets = listOf(
            packet(1, "Tomato", "Sungold", 2024),
            packet(2, "Basil"),
            packet(3, "Tomato", null, 2026),
            packet(4, "Tomato", "Sungold", 2026),
            packet(5, "Tomato", "Cherokee Purple", 2020),
        )

        val list = seedList(packets, query = "")

        assertEquals(
            listOf("Basil" to listOf(null), "Tomato" to listOf("Cherokee Purple", "Sungold", "Sungold", null)),
            list.varieties(),
        )
        assertEquals(listOf(4L, 1L), list.crops.last().packets.filter { it.variety == "Sungold" }.map { it.id })
    }

    @Test
    fun `used-up packets are hidden and counted`() {
        val packets = listOf(packet(1, "Lettuce", amount = SeedAmount.Empty), packet(2, "Basil"))

        val list = seedList(packets, query = " ")

        assertEquals(listOf("Basil"), list.crops.map { it.name })
        assertEquals(1, list.hiddenUsedUp)
    }

    @Test
    fun `every packet used up leaves an empty list and a count`() {
        val list = seedList(listOf(packet(1, "Lettuce", amount = SeedAmount.Empty)), query = "")

        assertTrue(list.crops.isEmpty())
        assertEquals(1, list.hiddenUsedUp)
    }

    @Test
    fun `search matches crop or variety and ignores case and spaces and and finds used-up packets`() {
        val packets = listOf(
            packet(1, "Lettuce", "Little Gem", amount = SeedAmount.Empty),
            packet(2, "Tomato", "Sungold"),
            packet(3, "Tomato", "Brandywine"),
        )

        assertEquals(listOf("Lettuce" to listOf("Little Gem")), seedList(packets, "  LETT").varieties())
        assertEquals(listOf("Tomato" to listOf("Sungold")), seedList(packets, "gold").varieties())
        assertEquals(0, seedList(packets, "gem").hiddenUsedUp)
        assertTrue(seedList(packets, "okra").crops.isEmpty())
    }

    @Test
    fun `no packets give an empty list`() {
        assertEquals(SeedList(emptyList(), hiddenUsedUp = 0), seedList(emptyList(), query = ""))
    }
}
