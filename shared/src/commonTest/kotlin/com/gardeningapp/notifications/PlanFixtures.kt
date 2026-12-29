package com.gardeningapp.notifications

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import kotlinx.datetime.LocalDate

internal val PlanToday = LocalDate(2026, 7, 6)

internal fun planting(id: Long = 1, planted: LocalDate = PlanToday.minusDays(30), isPlanned: Boolean = false) =
    Planting(
        id = id,
        bedId = 1,
        area = BedArea.foot(0, 0),
        cropId = 1,
        cropName = "Carrot",
        variety = "Nantes",
        sowing = Sowing.Sown,
        plantCount = null,
        plantedDate = planted,
        removedDate = null,
        notes = null,
        isCanceled = false,
        seedPacketId = null,
        isPlanned = isPlanned,
        harvestStartedDate = null,
        isNotifying = true,
    )

internal fun reminder(
    id: Long,
    due: LocalDate,
    type: ReminderType = ReminderType.Thin,
    plantingId: Long = 1,
    every: Int? = null,
    until: LocalDate? = null,
    daysBefore: Int = 0,
) = Reminder(
    id = id,
    plantingId = plantingId,
    type = type,
    dueDate = due,
    everyDays = every,
    untilDate = until,
    daysBefore = daysBefore,
)

internal fun gardenOf(vararg reminders: Reminder, plantings: List<Planting> = listOf(planting())) =
    NotificationSnapshot(
        isOn = true,
        reminders = reminders.toList(),
        plantings = plantings.associateBy { it.id },
        bedNames = mapOf(1L to "Bed 2"),
        usual = emptyMap(),
    )
