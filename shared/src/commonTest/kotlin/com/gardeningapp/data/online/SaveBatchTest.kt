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
        val batches = saveBatches(List(1_100) { change(it) }, setOf("home", "seeds"), formatVersion = 1)

        assertEquals(listOf(500, 500, 100), batches.map { it.records.size })
        assertTrue(batches.dropLast(1).all { batch -> batch.collections.none { it.isComplete } })
        assertEquals(setOf("home", "seeds"), batches.last().collections.map { it.id }.toSet())
        assertTrue(batches.last().collections.all { it.isComplete })
    }

    @Test
    fun `long records are split before the size limit`() {
        val batches = saveBatches(List(100) { change(it, chars = 20_000) }, emptySet(), formatVersion = 1)

        assertTrue(batches.size > 1)
        assertEquals(100, batches.sumOf { it.records.size })
        batches.forEach { batch -> assertTrue(batch.records.sumOf { it.contents.toString().length } < 1_000_000) }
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
}
