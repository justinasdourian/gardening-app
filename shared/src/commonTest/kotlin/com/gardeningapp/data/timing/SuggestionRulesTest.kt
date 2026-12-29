package com.gardeningapp.data.timing

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.data.plusDays
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class SuggestionRulesTest {
    private val planted = LocalDate(2026, 4, 1)
    private val usual = ReminderType.entries.filter { it != ReminderType.Custom }.associateWith(UsualReminder::default)
    private val suggestion = TimingSuggestion(70, 14, 30, 21)

    private fun planting(isPlanned: Boolean = false, harvestStarted: LocalDate? = null) = Planting(
        id = 1,
        bedId = 1,
        area = BedArea.foot(0, 0),
        cropId = 1,
        cropName = "Carrot",
        variety = null,
        sowing = Sowing.Sown,
        plantCount = null,
        plantedDate = planted,
        removedDate = null,
        notes = null,
        isCanceled = false,
        seedPacketId = null,
        isPlanned = isPlanned,
        harvestStartedDate = harvestStarted,
    )

    private fun usualReminder(type: ReminderType, days: Int, every: Int? = null) = Reminder(
        id = 5,
        plantingId = 1,
        type = type,
        dueDate = planted.plusDays(days),
        startingDays = days,
        everyDays = every,
    )

    private val thin = usualReminder(ReminderType.Thin, 21)
    private val fertilize = usualReminder(ReminderType.Fertilize, 28, 14)
    private val harvest = Reminder(id = 6, plantingId = 1, type = ReminderType.Harvest)

    private fun apply(reminder: Reminder, today: LocalDate = planted, planting: Planting = planting()) =
        SuggestionRules.apply(reminder, suggestion, planting, usual, today)

    @Test
    fun `usual thin and fertilize take the suggested days`() {
        val newThin = apply(thin)
        val newFertilize = apply(fertilize)

        assertEquals(planted.plusDays(14), newThin?.dueDate)
        assertEquals(ReminderSource.Suggested, newThin?.source)
        assertEquals(planted.plusDays(30), newFertilize?.dueDate)
        assertEquals(21, newFertilize?.everyDays)
    }

    @Test
    fun `an empty harvest date is filled and any other stays`() {
        val packet = harvest.copy(dueDate = planted.plusDays(50), startingDays = 50, source = ReminderSource.Packet)

        assertEquals(planted.plusDays(70), apply(harvest)?.dueDate)
        assertEquals(packet, apply(packet))
        assertEquals(harvest, apply(harvest, planting = planting(harvestStarted = planted.plusDays(3))))
    }

    @Test
    fun `a date or repeat she changed and a finished round stay as they are`() {
        val moved = thin.copy(dueDate = planted.plusDays(25))
        val repeated = fertilize.copy(everyDays = 7)
        val done = fertilize.copy(firstDoneDate = planted.plusDays(28), lastDoneDate = planted.plusDays(28))
        val added = thin.copy(source = ReminderSource.Her)

        for (hers in listOf(moved, repeated, done, added)) assertEquals(hers, apply(hers))
    }

    @Test
    fun `a repeat that moved on to a later round is still untouched`() {
        val skipped = fertilize.copy(dueDate = planted.plusDays(28 + 14 * 2))

        assertFalse(SuggestionRules.isHers(skipped, planted, usual, null))
        assertTrue(SuggestionRules.isHers(skipped.copy(dueDate = planted.plusDays(30)), planted, usual, null))
    }

    @Test
    fun `an untouched type the crop doesn't need is removed`() {
        val none = TimingSuggestion(70, null, null, null)

        assertNull(SuggestionRules.apply(thin, none, planting(), usual, planted))
        assertNull(SuggestionRules.apply(fertilize, none, planting(), usual, planted))
    }

    @Test
    fun `past days leave To do and a repeat starts at its next round`() {
        val today = planted.plusDays(60)

        val newThin = apply(thin, today)
        val newFertilize = apply(fertilize, today)
        val newHarvest = apply(harvest, planted.plusDays(90))

        assertEquals(true, newThin?.isDismissed)
        assertEquals(planted.plusDays(14), newThin?.dueDate)
        assertEquals(planted.plusDays(72), newFertilize?.dueDate)
        assertEquals(false, newFertilize?.isDismissed)
        assertEquals(true, newHarvest?.isDismissed)
    }

    @Test
    fun `a plan keeps its days however old its date is`() {
        val newThin = apply(thin, planted.plusDays(60), planting(isPlanned = true))

        assertEquals(planted.plusDays(14), newThin?.dueDate)
        assertEquals(false, newThin?.isDismissed)
    }

    @Test
    fun `a zone's number drops its letter`() {
        assertEquals(7, SuggestionRules.zoneNumber("7b"))
        assertEquals(10, SuggestionRules.zoneNumber("10a"))
        assertEquals(4, SuggestionRules.zoneNumber("4"))
    }
}
