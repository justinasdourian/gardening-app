package com.gardeningapp.ui.todo

import com.gardeningapp.data.Bed
import com.gardeningapp.data.Garden
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.components.CalendarMark
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.harvests.HarvestAnimation
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.reminders.ReminderBook
import com.gardeningapp.ui.reminders.ReminderSheet
import com.gardeningapp.ui.timing.TimingState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

enum class TodoView { List, Calendar }

/** A growing planting with no harvest date yet. */
data class UndatedHarvest(val reminderId: Long, val plantingId: Long, val name: String)

data class TodoUiState(
    /** False until the first read of the database finishes, so a full To do never flashes as empty. */
    val isLoaded: Boolean = false,
    val today: LocalDate,
    val view: TodoView = TodoView.List,
    val hasPlantings: Boolean = false,
    val sections: List<TodoSection> = emptyList(),
    val undated: List<UndatedHarvest> = emptyList(),
    /** The month and day the calendar shows. */
    val month: YearMonth = today.yearMonth,
    val day: LocalDate = today,
    val marks: Map<LocalDate, List<CalendarMark>> = emptyMap(),
    val dayLines: List<TodoLine> = emptyList(),
    /** The line whose actions are showing, by [TodoLine.key]. */
    val openKey: String? = null,
    /** Reminders unticked on the open group line. */
    val unticked: Set<Long> = emptySet(),
    val message: Message? = null,
    val plantings: List<Planting> = emptyList(),
    val beds: List<Bed> = emptyList(),
    val packets: Map<Long, SeedPacket> = emptyMap(),
    val reminderBook: ReminderBook = ReminderBook(),
    val plantingOverlay: PlantingOverlay = PlantingOverlay.None,
    val reminderSheet: ReminderSheet = ReminderSheet.None,
    /** The logged harvests of plantings still in the ground, oldest first. */
    val harvests: Map<Long, List<Harvest>> = emptyMap(),
    val harvestSheet: HarvestSheet = HarvestSheet.None,
    /** The animation after a harvest, or null. */
    val animation: HarvestAnimation? = null,
    val timing: TimingState = TimingState(),
    /** Every garden, oldest first. */
    val gardens: List<Garden> = emptyList(),
    /** The one garden she is looking at, or null for all of them. */
    val gardenFilter: Long? = null,
) {
    val filteredGarden: Garden? get() = gardens.firstOrNull { it.id == gardenFilter }
    fun plantingById(id: Long): Planting? = plantings.firstOrNull { it.id == id }

    fun bedById(id: Long): Bed? = beds.firstOrNull { it.id == id }
}
