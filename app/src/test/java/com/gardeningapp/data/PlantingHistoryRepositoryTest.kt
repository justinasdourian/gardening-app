package com.gardeningapp.data

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlantingHistoryRepositoryTest : DatabaseTestBase() {
    private val april = LocalDate.of(2026, 4, 15)
    private val july = LocalDate.of(2026, 7, 20)
    private val today = LocalDate.of(2026, 8, 1)

    private lateinit var repo: GardenRepository
    private var bedId = 0L

    @Before
    fun createRepository() = runTest {
        repo = GardenRepository(db, preferences)
        bedId = repo.addBed("Herbs", 4, 4, BedPlacement(0, 0))
    }

    private suspend fun plant(
        row: Int = 0,
        crop: String = "Kale",
        on: LocalDate = april,
        notes: String? = null,
    ): Long = repo.plantFoot(bedId, row, 0, crop, plantedDate = on, notes = notes, seedPacketId = null, today = today)

    private suspend fun history(): List<HistoryEntry> = repo.observeHistory().first()

    @Test
    fun `notes are trimmed at the end, blank becomes null and line breaks stay`() = runTest {
        val kept = plant(row = 0, notes = "  Great crop.\n\nGrow again.  \n")
        val blank = plant(row = 1, notes = " \n ")

        assertEquals("  Great crop.\n\nGrow again.", repo.getPlanting(kept)?.notes)
        assertNull(repo.getPlanting(blank)?.notes)
    }

    @Test
    fun `notes of 5000 characters are saved and 5001 are rejected`() = runTest {
        val id = plant()

        repo.updateNotes(id, "a".repeat(5_000))

        assertEquals(5_000, repo.getPlanting(id)?.notes?.length)
        assertFailsWith<IllegalArgumentException> { repo.updateNotes(id, "a".repeat(5_001)) }
        assertFailsWith<IllegalArgumentException> { plant(row = 1, notes = "a".repeat(5_001)) }
    }

    @Test
    fun `an emoji counts as one character toward the limit`() = runTest {
        val id = plant()
        val emoji = "🍅"

        repo.updateNotes(id, emoji.repeat(5_000))

        assertEquals(5_000, repo.getPlanting(id)?.notes?.let { it.codePointCount(0, it.length) })
        assertFailsWith<IllegalArgumentException> { repo.updateNotes(id, emoji.repeat(5_001)) }
    }

    @Test
    fun `updating a planting saves its notes with the other fields`() = runTest {
        val id = plant()

        repo.updatePlanting(
            id,
            "Kale",
            null,
            Sowing.Planted,
            1,
            april,
            notes = "Slow to start",
            seedPacketId = null,
            today = today,
        )

        assertEquals("Slow to start", repo.getPlanting(id)?.notes)
    }

    @Test
    fun `clearing saves the notes and the bed name in one step`() = runTest {
        val id = plant()

        repo.clearSquare(id, july, notes = "Bolted in July")

        val entry = history().single()
        assertEquals("Bolted in July", entry.planting.notes)
        assertEquals("Herbs", entry.bedName)
        assertEquals(july, entry.planting.removedDate)
    }

    @Test
    fun `renaming a bed after clearing leaves its history alone but a growing crop follows the rename`() = runTest {
        val cleared = plant(row = 0, crop = "Kale")
        val growing = plant(row = 1, crop = "Basil")
        repo.clearSquare(cleared, july, notes = null)

        repo.renameBed(bedId, "Salad bed")

        val names = history().associate { it.planting.id to it.bedName }
        assertEquals("Herbs", names[cleared])
        assertEquals("Salad bed", names[growing])
    }

    @Test
    fun `plantings in an archived bed still appear in history`() = runTest {
        val id = plant()
        repo.clearSquare(id, july, notes = null)
        assertEquals(BedRemoval.Archived, repo.removeBed(bedId, today))

        val entry = history().single()

        assertEquals("Herbs", entry.bedName)
        assertEquals(id, repo.observeHistoryEntry(id).first()?.planting?.id)
    }

    @Test
    fun `history lists newest planted first and leaves out planned and canceled plantings`() = runTest {
        val older = plant(row = 0, crop = "Kale", on = april)
        val newer = plant(row = 1, crop = "Basil", on = july)
        plant(row = 2, crop = "Peas", on = today.plusDays(10))
        val canceled = plant(row = 3, crop = "Beans", on = today.plusDays(5))
        repo.cancelPlan(canceled)

        assertEquals(listOf(newer, older), history().map { it.planting.id })
    }

    @Test
    fun `a planned planting stays out of history until it is marked planted`() = runTest {
        val planned = plant(on = today.plusDays(1))

        assertTrue(history().isEmpty())
        val reminders = ReminderRepository(db)
        val plant = reminders.observeReminders().first().single {
            it.plantingId == planned &&
                it.type == ReminderType.Plant
        }
        reminders.markDone(listOf(plant.id), today.plusDays(1), today.plusDays(1))

        assertEquals(listOf(planned), repo.observeHistory().first().map { it.planting.id })
    }

    @Test
    fun `canceling a plan clears it on its planned date and flags it`() = runTest {
        val plannedFor = today.plusDays(20)
        val id = plant(on = plannedFor)

        repo.cancelPlan(id)

        val planting = repo.getPlanting(id)
        assertEquals(plannedFor, planting?.removedDate)
        assertEquals(true, planting?.isCanceled)
    }

    @Test
    fun `only a planned planting can be canceled`() = runTest {
        val growing = plant(row = 0, on = april)
        val cleared = plant(row = 1, on = april)
        repo.clearSquare(cleared, july, notes = null)

        assertFailsWith<IllegalStateException> { repo.cancelPlan(growing) }
        assertFailsWith<IllegalStateException> { repo.cancelPlan(cleared) }
    }

    @Test
    fun `notes on a canceled plan are read-only and the plan has no details entry`() = runTest {
        val id = plant(on = today.plusDays(3))
        repo.cancelPlan(id)

        assertFailsWith<IllegalStateException> { repo.updateNotes(id, "nope") }
        assertNull(repo.observeHistoryEntry(id).first())
    }

    @Test
    fun `notes can be edited on a growing and a cleared planting`() = runTest {
        val growing = plant(row = 0)
        val cleared = plant(row = 1)
        repo.clearSquare(cleared, july, notes = null)

        repo.updateNotes(growing, "Still going")
        repo.updateNotes(cleared, "Done")

        assertEquals("Still going", repo.getPlanting(growing)?.notes)
        assertEquals("Done", repo.getPlanting(cleared)?.notes)
    }

    @Test
    fun `an empty garden has an empty history`() = runTest {
        assertTrue(GardenRepository(db, preferences).observeHistory().first().isEmpty())
    }
}
