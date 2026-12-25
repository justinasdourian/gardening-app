package com.gardeningapp.ui.planting

import com.gardeningapp.data.LastTime
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * What to show after a crop goes in the ground, one thing at a time: "How much is left?" for its packet, then the
 * planting if there is a "Last time" to tell her.
 */
class PlantingFollowUp(
    private val seeds: SeedRepository,
    private val reminders: ReminderRepository,
    private val today: () -> LocalDate,
) {
    /** [isShowingDetails] keeps the planting's sheet open even with nothing new to say. */
    suspend fun after(planting: Planting, isShowingDetails: Boolean): PlantingOverlay {
        if (planting.isPlanned) return PlantingOverlay.None
        val lastTimes = lastTimes(planting)
        val next = if (isShowingDetails || lastTimes.isNotEmpty()) {
            PlantingOverlay.Details(planting.id, lastTimes)
        } else {
            PlantingOverlay.None
        }
        return amountLeft(planting, next) ?: next
    }

    /**
     * At most once per packet per day. Counts as asked once shown, so skipping it for one planting skips it for the
     * rest of the day.
     */
    private suspend fun amountLeft(planting: Planting, next: PlantingOverlay): PlantingOverlay.AmountLeft? {
        val packetId = planting.seedPacketId ?: return null
        if (!seeds.claimAmountPrompt(packetId, today())) return null
        val packet = seeds.observePacket(packetId).first() ?: return null
        return PlantingOverlay.AmountLeft(packet, packet.amount, next)
    }

    private suspend fun lastTimes(planting: Planting): Map<ReminderType, LastTime> {
        val usual = reminders.settings.observeUsual().first()
        val types = reminders.observeReminders().first()
            .filter { it.plantingId == planting.id && !it.isFinished && it.type != ReminderType.Custom }
            .filter { it.type == ReminderType.Harvest || ReminderSchedule.isOn(it, usual) }
            .map { it.type }
        return types.mapNotNull { type -> reminders.lastTime(planting.id, type)?.let { type to it } }.toMap()
    }
}
