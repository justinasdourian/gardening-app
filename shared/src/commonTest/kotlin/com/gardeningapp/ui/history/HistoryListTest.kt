package com.gardeningapp.ui.history

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate

class HistoryListTest {
    private val today = LocalDate(2027, 10, 4)

    private fun entry(
        id: Long,
        crop: String,
        variety: String? = null,
        planted: LocalDate = today.minusDays(10),
        removed: LocalDate? = null,
        notes: String? = null,
    ) = HistoryEntry(
        planting = Planting(
            id = id,
            bedId = 1,
            area = BedArea.foot(0, 0),
            cropId = id,
            cropName = crop,
            variety = variety,
            sowing = Sowing.Planted,
            plantCount = 1,
            plantedDate = planted,
            removedDate = removed,
            notes = notes,
            isCanceled = false,
            seedPacketId = null,
        ),
        bedName = "Bed 1",
    )

    private val entries = listOf(
        entry(3, "Tomato", "Cherokee Purple", planted = LocalDate(2027, 5, 3)),
        entry(2, "Sugar snap peas", planted = LocalDate(2027, 3, 15)),
        entry(1, "Garlic", "Music", planted = LocalDate(2026, 12, 10)),
    )

    private fun matches(query: String) = historyYears(entries, query, today).flatMap { it.items }.map { it.plantingId }

    @Test
    fun `search matches part of a crop or variety and whatever the case and spacing`() {
        assertEquals(listOf(3L), matches("toma"))
        assertEquals(listOf(3L), matches("  cherokee   PURPLE "))
        assertEquals(listOf(2L), matches("snap  peas"))
        assertEquals(listOf(1L), matches("MUS"))
    }

    @Test
    fun `a blank search keeps everything and an unknown one keeps nothing`() {
        assertEquals(listOf(3L, 2L, 1L), matches("  "))
        assertEquals(emptyList(), historyYears(entries, "okra", today))
    }

    @Test
    fun `plantings sit under the year they went in and in the order given`() {
        val years = historyYears(entries, "", today)

        assertEquals(listOf(2027, 2026), years.map { it.year })
        assertEquals(listOf(3L, 2L), years.first().items.map { it.plantingId })
    }

    @Test
    fun `days in the ground run to the removal date and or to today while growing`() {
        val planted = today.minusDays(30)
        val growing = entry(1, "Kale", planted = planted)
        val cleared = entry(2, "Bean", planted = planted, removed = today.minusDays(5))

        val items = historyYears(listOf(growing, cleared), "", today).single().items

        assertEquals(listOf(30, 25), items.map { it.daysInGround })
    }

    @Test
    fun `the notes preview is the first line with text`() {
        val noted = entry(1, "Kale", notes = "\n  \nWorms in September.\nBounced back.")

        val items = historyYears(listOf(noted, entry(2, "Bean")), "", today).single().items

        assertEquals("Worms in September.", items.first().notesPreview)
        assertNull(items.last().notesPreview)
    }
}
