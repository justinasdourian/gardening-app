package com.gardeningapp.notifications

import com.gardeningapp.data.AreaOverlapException
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.GardenUndo
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.bed_in_garden
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.getString

/** What tapping Mark done, Mark planted or Start harvest came to. */
sealed interface DoneOutcome {
    /** The reminder was already answered or is gone, so there is only a notification to take down. */
    data object Answered : DoneOutcome

    data class Done(val item: DueNotification, val undo: GardenUndo) : DoneOutcome

    /** It couldn't be saved. */
    data class Failed(val item: DueNotification) : DoneOutcome
}

/** What a notification's buttons do to the garden, the same on both phones. Callers run one at a time. */
class ReminderActions(
    private val garden: GardenRepository,
    private val reminders: ReminderRepository,
    private val store: NotificationStore,
) {
    /** The garden as deciding on notifications reads it, sent again after every change. */
    fun snapshots(): Flow<NotificationSnapshot> = combine(
        store.isOn,
        reminders.observeReminders(),
        garden.observeAllPlantings(),
        bedNames(),
        reminders.settings.observeUsual(),
    ) { isOn, reminders, plantings, bedNames, usual ->
        NotificationSnapshot(
            isOn = isOn,
            reminders = reminders,
            plantings = plantings.associateBy { it.id },
            bedNames = bedNames,
            usual = usual,
        )
    }

    /** What to call each bed: with its garden, once she has two. */
    private fun bedNames(): Flow<Map<Long, String>> =
        combine(garden.observeAllBeds(), garden.gardens.all) { beds, gardens ->
            val names = gardens.takeIf { it.size > 1 }.orEmpty().associate { it.id to it.name }
            beds.associate { bed ->
                val gardenName = names[bed.gardenId]
                bed.id to (gardenName?.let { getString(Res.string.bed_in_garden, bed.name, it) } ?: bed.name)
            }
        }

    /** A button on a notification that spoke of [posted]: records [today]. */
    suspend fun markDone(reminderId: Long, posted: LocalDate, today: LocalDate): DoneOutcome {
        val item = itemFor(reminderId, today)?.takeUnless { isAnsweredSince(it.reminder, posted) }
            ?: return DoneOutcome.Answered
        return try {
            DoneOutcome.Done(item, reminders.markDone(listOf(reminderId), today, today))
        } catch (e: IllegalArgumentException) {
            // A day now before the planted date, after flying west.
            DoneOutcome.Failed(item)
        } catch (e: IllegalStateException) {
            DoneOutcome.Failed(item)
        }
    }

    /** Takes [undo] back. Returns the notification to show again, or null when there is nothing to bring back. */
    suspend fun undo(reminderId: Long, undo: GardenUndo, today: LocalDate): DueNotification? = try {
        reminders.undos.undo(undo)
        itemFor(reminderId, today)
    } catch (e: AreaOverlapException) {
        null
    } catch (e: IllegalStateException) {
        // Cleared since.
        null
    }

    /** The notification a button belongs to, or null once its reminder is answered or gone. */
    private suspend fun itemFor(reminderId: Long, today: LocalDate): DueNotification? {
        val snapshot = snapshots().first()
        val reminder = snapshot.reminders.firstOrNull { it.id == reminderId } ?: return null
        val planting = snapshot.plantings[reminder.plantingId] ?: return null
        val due = ReminderSchedule.dueOn(reminder, planting, today) ?: return null
        if (!NotificationPlan.isCurrent(snapshot, reminderId, due, today)) return null
        return DueNotification(reminder, planting, snapshot.bedNames[planting.bedId].orEmpty(), due)
    }

    /**
     * A repeat has only moved on once answered, so it still looks current. Its stored date being past [posted] says
     * it was answered; a round that merely rolled over leaves the stored date behind.
     */
    private fun isAnsweredSince(reminder: Reminder, posted: LocalDate): Boolean = reminder.type != ReminderType.Plant &&
        reminder.type != ReminderType.Harvest &&
        reminder.dueDate?.let { it > posted } == true
}
