package com.gardeningapp.ui.settings

import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderSettings
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SavedReminder
import com.gardeningapp.data.UsualReminder

private const val DEFAULT_EVERY_DAYS = 14

/**
 * The sheet for a usual timing, or for one reminder in her own list when [type] is [ReminderType.Custom]. [days] is the
 * notice for Plant and Harvest, and days after planting for the rest.
 */
data class TimingForm(
    val type: ReminderType,
    val days: Int,
    val savedId: Long? = null,
    /** Custom only: her words. */
    val title: String = "",
    val isRepeating: Boolean = false,
    val everyDays: Int = DEFAULT_EVERY_DAYS,
) {
    val isNotice: Boolean get() = type == ReminderType.Plant || type == ReminderType.Harvest

    val canRepeat: Boolean get() = !isNotice

    val canSave: Boolean get() = type != ReminderType.Custom || title.isNotBlank()

    private val minDays: Int get() = if (isNotice) 0 else 1

    fun withDays(days: Int): TimingForm = copy(days = days.coerceIn(minDays, ReminderSettings.MAX_DAYS))

    fun withEveryDays(days: Int): TimingForm = copy(everyDays = days.coerceIn(ReminderRepository.EVERY_DAYS))

    fun withTitle(title: String): TimingForm {
        val max = ReminderRepository.MAX_TITLE_LENGTH
        val isShort = title.codePointCount(0, title.length) <= max
        return copy(title = if (isShort) title else title.substring(0, title.offsetByCodePoints(0, max)))
    }

    val savedEveryDays: Int? get() = everyDays.takeIf { isRepeating && canRepeat }

    companion object {
        fun of(usual: UsualReminder) = TimingForm(
            type = usual.type,
            days = usual.days,
            isRepeating = usual.everyDays != null,
            everyDays = usual.everyDays ?: DEFAULT_EVERY_DAYS,
        )

        fun of(saved: SavedReminder) = TimingForm(
            type = ReminderType.Custom,
            days = saved.days,
            savedId = saved.id,
            title = saved.title,
            isRepeating = saved.everyDays != null,
            everyDays = saved.everyDays ?: DEFAULT_EVERY_DAYS,
        )
    }
}
