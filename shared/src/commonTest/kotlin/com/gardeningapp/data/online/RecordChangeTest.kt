package com.gardeningapp.data.online

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.json.JsonObject

class RecordChangeTest {
    private val base = listOf(garden(), bed(), planting("kale"))

    private fun places(changes: List<RecordChange>) = changes.map { "${it.collectionId}/${it.id}" }

    @Test
    fun `new records go parents first with no base`() {
        val changes = recordChanges(base.reversed(), saved = emptyList())

        assertEquals(listOf("home/home", "home/bed", "home/kale"), places(changes))
        assertEquals(listOf(0L, 0L, 0L), changes.map { it.base })
    }

    @Test
    fun `only what changed is sent`() {
        val edited = listOf(garden(), bed(), planting("kale", notes = "new"))

        val change = recordChanges(edited, saved(base)).single()

        assertEquals("kale", change.id)
        assertEquals(7, change.base)
    }

    @Test
    fun `the order of a record's fields is no change`() {
        val reordered = base.map { record ->
            record.copy(contents = JsonObject(record.contents.entries.reversed().associate { it.key to it.value }))
        }

        assertEquals(emptyList(), recordChanges(reordered, saved(base)))
    }

    @Test
    fun `deletions have no contents and go children first`() {
        val changes = recordChanges(listOf(garden()), saved(base))

        assertEquals(listOf("home/kale", "home/bed"), places(changes))
        changes.forEach { assertNull(it.contents) }
    }

    @Test
    fun `a record saved as deleted is not deleted again`() {
        val gone = saved(base).map { if (it.recordId == "kale") it.copy(fingerprint = DELETED_FINGERPRINT) else it }

        assertEquals(emptyList(), recordChanges(listOf(garden(), bed()), gone))
    }

    @Test
    fun `a record that comes back after its deletion is saved on top of it`() {
        val gone = saved(base).map { if (it.recordId == "kale") it.copy(fingerprint = DELETED_FINGERPRINT) else it }

        val change = recordChanges(base, gone).single()

        assertEquals("kale" to 7L, change.id to change.base)
    }

    @Test
    fun `a moved bed leaves its old garden straight after it arrives`() {
        val last = listOf(garden(), garden("plot", "Plot"), bed(), planting("kale"))
        val moved = listOf(
            garden(),
            garden("plot", "Plot"),
            bed(gardenId = "plot"),
            planting("kale", gardenId = "plot"),
        )

        val places = places(recordChanges(moved, saved(last)))

        assertEquals(listOf("plot/bed", "home/bed", "plot/kale", "home/kale"), places)
    }

    @Test
    fun `a moved bed is added before it is taken away`() {
        val moved = listOf(garden(), garden("plot", "Plot"), bed(gardenId = "plot"))
        val last = listOf(garden(), garden("plot", "Plot"), bed())

        assertEquals(listOf("plot/bed", "home/bed"), places(recordChanges(moved, saved(last))))
    }
}
