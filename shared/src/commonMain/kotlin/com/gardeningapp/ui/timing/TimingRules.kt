package com.gardeningapp.ui.timing

import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.timing.SuggestionError
import com.gardeningapp.data.timing.SuggestionRequest
import com.gardeningapp.ui.reminders.ReminderBook
import com.gardeningapp.ui.reminders.ReminderRow
import kotlinx.datetime.LocalDate

/** Whether [planting] can still be given suggested timing: growing or planned, and not yet answered. */
fun canSuggest(planting: Planting, timing: TimingState): Boolean =
    timing.isOn && planting.isActive && planting.suggestedZone == null && planting.harvestStartedDate == null

/** Why the last request for [planting] as it is now failed, or null. */
fun suggestionError(planting: Planting, timing: TimingState): SuggestionError? =
    (timing.requests[planting.id] as? SuggestionRequest.Failed)?.takeIf { it.isFor(planting) }?.error

fun isLoadingTiming(planting: Planting, timing: TimingState): Boolean =
    timing.requests[planting.id] == SuggestionRequest.Loading

/** Asking again the same day, or about the same name, would only get the same answer. */
fun isFinalError(error: SuggestionError?): Boolean =
    error == SuggestionError.DailyLimit || error == SuggestionError.NotACrop

/** Whether the map's tray offers to suggest timing: there is no harvest date to show. */
fun traySuggests(planting: Planting, book: ReminderBook, timing: TimingState): Boolean = canSuggest(planting, timing) &&
    book.of(planting.id).any { it.type == ReminderType.Harvest && it.dueDate == null }

/** The suggested Fertilize reminder while her usual timing has Fertilize off, to add with a button, or null. */
fun fertilizeOffer(planting: Planting, book: ReminderBook, today: LocalDate): ReminderRow? {
    if (planting.suggestedZone == null) return null
    val reminder = book.of(planting.id).firstOrNull {
        it.type == ReminderType.Fertilize && it.source == ReminderSource.Suggested && !it.isFinished &&
            !ReminderSchedule.isOn(it, book.usual)
    } ?: return null
    return ReminderRow(reminder, ReminderSchedule.dueOn(reminder, planting, today))
}
