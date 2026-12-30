package com.gardeningapp.ui.reminders

import com.gardeningapp.data.GardenUndo
import com.gardeningapp.data.LastTime
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_harvest_start_updated
import com.gardeningapp.shared.resources.reminder_message_added
import com.gardeningapp.shared.resources.reminder_message_cleared
import com.gardeningapp.shared.resources.reminder_message_deleted
import com.gardeningapp.shared.resources.reminder_message_done
import com.gardeningapp.shared.resources.reminder_message_harvest_deleted
import com.gardeningapp.shared.resources.reminder_message_harvest_started
import com.gardeningapp.shared.resources.reminder_message_harvest_updated
import com.gardeningapp.shared.resources.reminder_message_moved
import com.gardeningapp.shared.resources.reminder_message_not_done
import com.gardeningapp.shared.resources.reminder_message_plan_moved
import com.gardeningapp.shared.resources.reminder_message_planted
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.shared.resources.reminder_message_skipped_last
import com.gardeningapp.shared.resources.reminder_message_updated
import com.gardeningapp.shared.resources.reminder_type_harvest
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.MessageArg
import com.gardeningapp.ui.planting.displayName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.yearMonth

/**
 * Everything she can do to a reminder. It moves [sheet] between the reminder sheets and posts what happened, with
 * Undo, to [message].
 */
class ReminderEditor(
    private val reminders: ReminderRepository,
    private val scope: CoroutineScope,
    private val sheet: MutableStateFlow<ReminderSheet>,
    private val message: MutableStateFlow<Message?>,
    private val today: () -> LocalDate,
    private val book: () -> ReminderBook,
    private val plantingAt: (Long) -> Planting?,
    /** A planned planting was just marked planted. */
    private val onPlanted: (plantingId: Long) -> Unit,
) {
    fun dismiss() {
        sheet.value = ReminderSheet.None
    }

    fun dismissMessage(shown: Message) {
        message.compareAndSet(shown, null)
    }

    /**
     * A tap on a reminder: a finished one asks which day, the rest open the edit sheet. [offersFinish] is false from To
     * do, where the line has its own button for that.
     */
    fun open(reminderId: Long, offersFinish: Boolean = true) {
        val reminder = book().byId(reminderId) ?: return
        val done = reminder.lastDoneDate
        if (reminder.isFinished && done != null) pickDoneDay(reminder, done) else edit(reminder, offersFinish)
    }

    fun add(plantingId: Long) {
        sheet.value = ReminderSheet.Add(plantingId)
    }

    /** Adds Thin or Fertilize, or opens the one the planting already has, switched off. */
    fun addType(type: ReminderType) {
        val planting = addingTo() ?: return
        val existing = book().of(planting.id).firstOrNull { it.type == type && !it.isFinished }
        if (existing != null) return edit(existing)
        val usual = book().usual[type] ?: UsualReminder.default(type)
        openForm(planting, type) { lastTime ->
            EditReminderForm.adding(type, planting, today(), usual.days, usual.everyDays, lastTime = lastTime)
        }
    }

    /** Adds one from her own list, or a new one when [savedReminderId] is null. */
    fun addCustom(savedReminderId: Long?) {
        val planting = addingTo() ?: return
        val saved = book().saved.firstOrNull { it.id == savedReminderId }
        sheet.value = ReminderSheet.Edit(
            EditReminderForm.adding(
                type = ReminderType.Custom,
                planting = planting,
                today = today(),
                days = saved?.days ?: 0,
                everyDays = saved?.everyDays,
                title = saved?.title.orEmpty(),
                savedReminderId = saved?.id,
            ),
        )
    }

    fun change(change: (EditReminderForm) -> EditReminderForm) {
        sheet.update { if (it is ReminderSheet.Edit) ReminderSheet.Edit(change(it.form)) else it }
    }

    fun save() {
        val form = currentForm()?.takeIf { it.canSave } ?: return
        val planting = plantingAt(form.plantingId) ?: run {
            message.value = Message(Res.string.reminder_message_save_failed)
            return
        }
        change { it.copy(isSaving = true) }
        attempt(onFailure = { change { it.copy(isSaving = false) } }) {
            val original = form.original
            val undo = if (original == null) {
                reminders.add(form.plantingId, form.type, form.draft(), form.savedReminderId)
            } else {
                reminders.update(original.id, form.draft())
            }
            message.value = savedMessage(form, planting, undo)
            dismiss()
        }
    }

    /** Marks it done today, or asks which day when its date has passed. */
    fun finish(reminderId: Long) {
        val reminder = book().byId(reminderId) ?: return
        val planting = plantingAt(reminder.plantingId) ?: return
        val due = ReminderSchedule.dueOn(reminder, planting, today())
        if (due != null && due < today()) askDay(reminderId, isCalendarShown = false) else finishOn(reminderId, today())
    }

    /** Marks a group line's reminders done together: today, or asking which day when their date has passed. */
    fun finishAll(reminderIds: List<Long>) {
        if (reminderIds.size == 1) return finish(reminderIds.single())
        val reminder = reminderIds.firstOrNull()?.let { book().byId(it) } ?: return
        val planting = plantingAt(reminder.plantingId) ?: return
        val due = ReminderSchedule.dueOn(reminder, planting, today())
        if (due == null || due >= today()) return finishAllOn(reminderIds, today())
        sheet.value = ReminderSheet.PickDay(
            plantingId = reminder.plantingId,
            reminderId = reminder.id,
            kind = DayKind.Finish,
            month = today().yearMonth,
            isCalendarShown = false,
            groupIds = reminderIds,
        )
    }

    private fun finishAllOn(reminderIds: List<Long>, day: LocalDate) {
        val first = reminderIds.firstOrNull()?.let { book().byId(it) } ?: return
        attempt {
            val undo = reminders.markDone(reminderIds, day, today())
            dismiss()
            message.value = groupDoneMessage(first, reminderIds.size, undo)
        }
    }

    /** Empties Earlier in To do, or only [gardenId]'s part of it. Nothing is marked done. */
    fun clearEarlier(gardenId: Long? = null) = attempt {
        val undo = reminders.clearEarlier(today(), gardenId)
        message.value = Message(Res.string.reminder_message_cleared, undo = undo)
    }

    fun askDay(reminderId: Long, isCalendarShown: Boolean) {
        val reminder = book().byId(reminderId) ?: return
        val month = today().yearMonth
        sheet.value =
            ReminderSheet.PickDay(reminder.plantingId, reminderId, DayKind.Finish, month, isCalendarShown)
    }

    fun finishOn(reminderId: Long, day: LocalDate) {
        val reminder = book().byId(reminderId) ?: return
        val planting = plantingAt(reminder.plantingId) ?: return
        attempt {
            val undo = reminders.markDone(listOf(reminderId), day, today())
            dismiss()
            message.value = doneMessage(reminder, planting, undo)
            if (reminder.type == ReminderType.Plant) onPlanted(planting.id)
        }
    }

    fun showLastDone(reminderId: Long) {
        val reminder = book().byId(reminderId) ?: return
        pickDoneDay(reminder, reminder.lastDoneDate ?: return)
    }

    /** Asks which day harvesting started, to correct it or take it back. */
    fun showHarvestStart(plantingId: Long) {
        // Only her own start day can be corrected. A logged harvest is edited instead.
        val started = plantingAt(plantingId)?.ownHarvestStartDate ?: return
        sheet.value =
            ReminderSheet.PickDay(plantingId, null, DayKind.HarvestStart, started.yearMonth, true)
    }

    fun showCalendar() = updatePicker { it.copy(isCalendarShown = true) }

    fun changeMonth(month: YearMonth) = updatePicker { it.copy(month = month) }

    fun pickDay(day: LocalDate) {
        val picker = sheet.value as? ReminderSheet.PickDay ?: return
        val reminderId = picker.reminderId
        when (picker.kind) {
            DayKind.Finish -> if (picker.groupIds.isEmpty()) {
                finishOn(reminderId ?: return, day)
            } else {
                finishAllOn(picker.groupIds, day)
            }

            DayKind.Correct -> correctDoneDay(reminderId ?: return, day)

            DayKind.HarvestStart -> setHarvestStart(picker.plantingId, day)
        }
    }

    fun markNotDone() {
        val picker = sheet.value as? ReminderSheet.PickDay ?: return
        if (picker.kind == DayKind.HarvestStart) return setHarvestStart(picker.plantingId, null)
        val reminder = picker.reminderId?.let { book().byId(it) } ?: return
        attempt {
            val undo = reminders.markNotDone(reminder.id)
            dismiss()
            message.value = Message(Res.string.reminder_message_not_done, listOf(reminder.titleArg), undo)
        }
    }

    fun skip() {
        val form = currentForm() ?: return
        val reminder = form.original ?: return
        val skipped = form.originalDate ?: return
        attempt {
            val undo = reminders.skip(reminder.id, today())
            dismiss()
            message.value = Message(Res.string.reminder_message_skipped_last, listOf(reminder.titleArg, skipped), undo)
        }
    }

    fun askDelete() {
        askDelete(currentForm()?.original?.id ?: return)
    }

    fun askDelete(reminderId: Long) {
        val reminder = book().byId(reminderId) ?: return
        sheet.value = ReminderSheet.ConfirmDelete(reminder.plantingId, reminder.id)
    }

    fun confirmDelete() {
        val confirm = sheet.value as? ReminderSheet.ConfirmDelete ?: return
        val reminder = book().byId(confirm.reminderId) ?: return dismiss()
        dismiss()
        attempt {
            val undo = reminders.delete(reminder.id)
            message.value = if (reminder.type == ReminderType.Harvest) {
                Message(Res.string.reminder_message_harvest_deleted, undo = undo)
            } else {
                Message(Res.string.reminder_message_deleted, listOf(reminder.titleArg), undo)
            }
        }
    }

    fun setNotifying(plantingId: Long, isNotifying: Boolean) = attempt {
        reminders.setNotifying(plantingId, isNotifying)
    }

    private fun edit(reminder: Reminder, offersFinish: Boolean = true) {
        val planting = plantingAt(reminder.plantingId) ?: return
        openForm(planting, reminder.type) {
            EditReminderForm.editing(reminder, planting, today(), it).copy(offersFinish = offersFinish)
        }
    }

    /** Looks up how long it took last time before showing the sheet. */
    private fun openForm(planting: Planting, type: ReminderType, form: (lastTime: LastTime?) -> EditReminderForm) {
        val hasLastTime = type == ReminderType.Harvest || type == ReminderType.Thin || type == ReminderType.Fertilize
        scope.launch {
            val lastTime = if (hasLastTime) reminders.lastTime(planting.id, type) else null
            sheet.value = ReminderSheet.Edit(form(lastTime))
        }
    }

    private fun pickDoneDay(reminder: Reminder, done: LocalDate) {
        sheet.value = ReminderSheet.PickDay(
            plantingId = reminder.plantingId,
            reminderId = reminder.id,
            kind = DayKind.Correct,
            month = done.yearMonth,
            isCalendarShown = true,
        )
    }

    private fun correctDoneDay(reminderId: Long, day: LocalDate) = attempt {
        val undo = reminders.changeDoneDay(reminderId, day, today())
        dismiss()
        val after = current(reminderId)
        val next = after.dueDate.takeIf { after.everyDays != null && !after.isFinished }
        message.value = if (next == null) {
            Message(Res.string.reminder_message_updated, listOf(after.titleArg), undo)
        } else {
            Message(Res.string.reminder_message_moved, listOf(after.titleArg, next), undo)
        }
    }

    private fun setHarvestStart(plantingId: Long, day: LocalDate?) = attempt {
        val undo = reminders.setHarvestStarted(plantingId, day, today())
        dismiss()
        message.value = if (day == null) {
            Message(
                Res.string.reminder_message_not_done,
                listOf(MessageArg.Text(Res.string.reminder_type_harvest)),
                undo,
            )
        } else {
            Message(Res.string.message_harvest_start_updated, undo = undo)
        }
    }

    private fun doneMessage(reminder: Reminder, planting: Planting, undo: GardenUndo): Message = when (reminder.type) {
        ReminderType.Plant ->
            Message(Res.string.reminder_message_planted, listOf(planting.displayName), undo)

        ReminderType.Harvest -> Message(Res.string.reminder_message_harvest_started, undo = undo)

        else -> Message(Res.string.reminder_message_done, listOf(reminder.titleArg), undo)
    }

    private fun savedMessage(form: EditReminderForm, planting: Planting, undo: GardenUndo): Message {
        val due = requireNotNull(form.due) { "Save is off without a date" }
        val title = form.original?.titleArg
            ?: form.title.trim().takeIf { form.type == ReminderType.Custom }
            ?: MessageArg.Text(form.type.labelRes)
        val days = form.plantedDate.daysUntil(due)
        val timing: Any = if (form.isRelative) {
            MessageArg.DaysAfterPlanting(days, form.sowing == Sowing.Sown)
        } else {
            due
        }
        return when {
            form.original == null -> Message(Res.string.reminder_message_added, listOf(title, timing), undo)

            due == form.originalDate && form.type == ReminderType.Harvest ->
                Message(Res.string.reminder_message_harvest_updated, undo = undo)

            due == form.originalDate -> Message(Res.string.reminder_message_updated, listOf(title), undo)

            form.type == ReminderType.Plant ->
                Message(Res.string.reminder_message_plan_moved, listOf(planting.displayName, due), undo)

            else -> Message(Res.string.reminder_message_moved, listOf(title, timing), undo)
        }
    }

    private suspend fun current(reminderId: Long): Reminder =
        reminders.observeReminders().first().first { it.id == reminderId }

    private fun addingTo(): Planting? = (sheet.value as? ReminderSheet.Add)?.let { plantingAt(it.plantingId) }

    private fun currentForm(): EditReminderForm? = (sheet.value as? ReminderSheet.Edit)?.form

    private fun updatePicker(change: (ReminderSheet.PickDay) -> ReminderSheet.PickDay) {
        sheet.update { if (it is ReminderSheet.PickDay) change(it) else it }
    }

    /** Runs a write, and says so when it can't be saved, such as when the planting was cleared meanwhile. */
    private fun attempt(onFailure: () -> Unit = {}, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: IllegalArgumentException) {
                // Also a day that is now before the planted date, after flying west.
                fail(onFailure)
            } catch (e: IllegalStateException) {
                fail(onFailure)
            }
        }
    }

    private fun fail(onFailure: () -> Unit) {
        onFailure()
        message.value = Message(Res.string.reminder_message_save_failed)
    }
}
