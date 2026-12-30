package com.gardeningapp.data.online

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SaveBatchTest {
    private fun change(id: Int, collection: String = "home", chars: Int = 1) = RecordChange(
        collection,
        "r$id",
        "planting",
        base = 0,
        contents = buildJsonObject { put("notes", JsonPrimitive("x".repeat(chars))) },
    )

    @Test
    fun `collections are complete only in the last request`() {
        val batches = saveBatches(List(450) { change(it) }, setOf("home", "seeds"), formatVersion = 1)

        assertEquals(listOf(200, 200, 50), batches.map { it.records.size })
        assertTrue(batches.dropLast(1).all { batch -> batch.collections.none { it.isComplete } })
        assertEquals(setOf("home", "seeds"), batches.last().collections.map { it.id }.toSet())
        assertTrue(batches.last().collections.all { it.isComplete })
    }

    @Test
    fun `long records are split before the size limit`() {
        val batches = saveBatches(List(100) { change(it, chars = 20_000) }, emptySet(), formatVersion = 1)

        assertTrue(batches.size > 1)
        assertEquals(100, batches.sumOf { it.records.size })
        batches.forEach { batch -> assertTrue(batch.records.sumOf { it.contents.toString().length } < 250_000) }
    }

    @Test
    fun `an empty collection is still sent to be marked complete`() {
        val batch = saveBatches(emptyList(), setOf("seeds"), formatVersion = 1).single()

        assertEquals(listOf(SavingCollection("seeds", 1, isComplete = true)), batch.collections)
    }

    @Test
    fun `more collections than a request holds are completed in groups`() {
        val ids = (1..120).map { "g$it" }.toSet()

        val batches = saveBatches(emptyList(), ids, formatVersion = 1)

        assertEquals(listOf(50, 50, 20), batches.map { it.collections.size })
    }

    @Test
    fun `a moved bed's two halves are never split at the record limit`() {
        for (before in 195..201) {
            val moved = listOf(change(1_000, "plot").copy(id = "bed"), RecordChange("home", "bed", "bed", 1, null))

            val batches = saveBatches(List(before) { change(it) } + moved, emptySet(), formatVersion = 1)

            assertEquals(1, batches.count { batch -> batch.records.any { it.id == "bed" } }, "after $before")
            assertTrue(batches.all { it.records.size <= 200 })
        }
    }

    @Test
    fun `a moved bed's two halves are never split at the size limit`() {
        for (chars in 9_000..11_000 step 50) {
            val moved = listOf(change(1_000, "plot", chars), RecordChange("home", "r1000", "bed", 1, null))

            val batches = saveBatches(List(19) { change(it, chars = 10_000) } + moved, emptySet(), formatVersion = 1)

            assertEquals(1, batches.count { batch -> batch.records.any { it.id == "r1000" } }, "at $chars")
        }
    }

    @Test
    fun `removals too many for one request follow the one that shows where they went`() {
        val added = List(300) { change(it, "plot") }
        val removed = added.map { RecordChange("home", it.id, it.kind, 1, null) }

        val batches = saveBatches(added + removed, setOf("plot"), formatVersion = 1)

        val shown = batches.indexOfFirst { batch -> batch.collections.any { it.isComplete } }
        val firstRemoval = batches.indexOfFirst { batch -> batch.records.any { it.contents == null } }
        val lastAddition = batches.indexOfLast { batch -> batch.records.any { it.contents != null } }
        assertEquals(shown, firstRemoval)
        assertTrue(lastAddition <= shown)
        assertEquals(600, batches.sumOf { it.records.size })
        assertTrue(batches.all { it.records.size <= 200 })
    }
}
