package com.gardeningapp.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.gardeningapp.R
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.ReminderUndo
import com.gardeningapp.ui.reminders.groupDoneMessage
import com.gardeningapp.ui.theme.GardenTheme
import java.time.LocalDate
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val Today: LocalDate = LocalDate.of(2026, 4, 1)

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-rUS")
class MessageHostTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var message by mutableStateOf<Message?>(null)

    private val undo = ReminderUndo()
    private val thin = MessageArg.Text(R.string.reminder_type_thin)
    private val date = LocalDate.of(2026, 4, 5)

    private fun show() {
        composeRule.setContent {
            GardenTheme { MessageHost(message = message, today = Today, onDismiss = {}, onUndo = {}) }
        }
    }

    private fun assertShows(shown: Message, text: String) {
        message = shown
        composeRule.onNodeWithText(text).assertExists()
    }

    private fun group(type: ReminderType, count: Int, title: String? = null) =
        groupDoneMessage(Reminder(plantingId = 1, type = type, title = title), count, undo)

    private fun typeSwitch(pluralsRes: Int, count: Int) =
        Message(args = listOf(thin, count), undo = undo, pluralsRes = pluralsRes, quantity = count)

    @Test
    fun `marking a group done says how many`() {
        show()

        assertShows(group(ReminderType.Plant, 2), "2 crops planted.")
        assertShows(group(ReminderType.Harvest, 2), "2 harvests started.")
        assertShows(group(ReminderType.Thin, 2), "2 plantings thinned.")
        assertShows(group(ReminderType.Fertilize, 1), "1 planting fertilized.")
        assertShows(group(ReminderType.Custom, 3, "Water"), "Water marked done for 3 plantings.")
    }

    @Test
    fun `turning a reminder type off or on says how many reminders changed`() {
        show()

        assertShows(typeSwitch(R.plurals.reminder_message_type_on, 2), "Thin reminders are on. 2 reminders added.")
        assertShows(typeSwitch(R.plurals.reminder_message_type_off, 1), "Thin reminders are off. 1 reminder hidden.")
    }

    @Test
    fun `every message the app can show renders with its arguments`() {
        val samples = samples()
        show()

        samples.forEach { (shown, text) -> assertShows(shown, text) }

        assertEquals(messageResources(), samples.map { (shown, _) -> shown.resource() }.toSet())
    }

    private fun Message.resource() = if (pluralsRes != 0) pluralsRes else textRes

    /** Every string and plural named like a message, less the errors that are shown inline instead. */
    private fun messageResources(): Set<Int> {
        val inline = setOf("error_notes_save_failed", "error_save_failed", "error_bed_name_taken") +
            setOf("error_cancel_plan_failed", "error_clear_failed")
        return listOf(R.string::class.java, R.plurals::class.java)
            .flatMap { it.fields.toList() }
            .filter { field -> listOf("message_", "reminder_message_", "error_").any(field.name::startsWith) }
            .filterNot { it.name in inline }
            .map { it.getInt(null) }
            .toSet()
    }

    private fun text(textRes: Int, vararg args: Any) = Message(textRes, args.toList(), undo)

    private fun samples(): List<Pair<Message, String>> =
        gardenSamples() + reminderSamples() + groupSamples() + switchSamples()

    private fun gardenSamples() = listOf(
        text(R.string.message_add_bed_tip) to "To add a bed, press and hold open ground.",
        text(R.string.message_bed_added, "Bed 1") to "Bed 1 added. Drag it into place.",
        text(R.string.message_bed_overlap) to "Beds can’t overlap. Drag it to open ground.",
        text(R.string.message_bed_removed, "Bed 1") to "Bed 1 removed.",
        text(R.string.message_bed_archived, "Bed 1") to
            "Bed 1 removed. What you grew there is still in History.",
        text(R.string.message_no_room_to_rotate) to "No room to rotate here. Try moving the bed first.",
        text(R.string.message_crop_cleared, "Tomato") to "Tomato cleared. Find it in History.",
        text(R.string.message_crop_added, "Tomato") to "Tomato added.",
        text(R.string.error_areas_overlap) to
            "Plantings can’t overlap. Move it to open ground, or make it smaller.",
        text(R.string.error_add_bed_failed) to "Couldn’t add the bed. Check the name and try again.",
        text(R.string.error_resize_failed, "Tomato") to "Couldn’t change the size of the Tomato. Try again.",
        text(R.string.error_move_failed, "Tomato") to "Couldn’t move the Tomato. Try again.",
    )

    private fun reminderSamples() = listOf(
        text(R.string.reminder_message_done, thin) to "Thin marked done.",
        text(R.string.reminder_message_done_next, "Water", date) to "Water marked done. Next is Sun, Apr 5.",
        text(R.string.reminder_message_planted, "Tomato") to "Tomato planted.",
        text(R.string.reminder_message_harvest_started) to "Harvest started.",
        text(R.string.reminder_message_moved, thin, MessageArg.DaysAfterPlanting(21, isSown = true)) to
            "Thin moved to 21 days after sowing.",
        text(R.string.reminder_message_plan_moved, "Tomato", date) to "Tomato moved to Sun, Apr 5.",
        text(R.string.reminder_message_updated, thin) to "Thin updated.",
        text(R.string.reminder_message_added, "Water", MessageArg.DaysAfterPlanting(1, isSown = false)) to
            "Water added for 1 day after planting.",
        text(R.string.reminder_message_skipped, "Water", date, date.plusDays(7)) to
            "Water skipped for Sun, Apr 5. Next is Sun, Apr 12.",
        text(R.string.reminder_message_skipped_last, "Water", LocalDate.of(2027, 4, 5)) to
            "Water skipped for Mon, Apr 5, 2027.",
        text(R.string.reminder_message_deleted, thin) to "Thin deleted.",
        text(R.string.reminder_message_harvest_deleted) to "Harvest reminder deleted. The date stays.",
        text(R.string.reminder_message_not_done, thin) to "Thin marked not done.",
        text(R.string.reminder_message_plan_canceled, "Tomato") to "Plan for Tomato canceled.",
        text(R.string.reminder_message_undo_failed, "Tomato") to
            "Couldn’t bring Tomato back. Another planting is there now. Add it again on open ground.",
        text(R.string.reminder_message_save_failed) to "Couldn’t save your change. Try again.",
        text(R.string.reminder_message_cleared) to "Earlier reminders cleared.",
    )

    private fun groupSamples() = listOf(
        group(ReminderType.Plant, 2) to "2 crops planted.",
        group(ReminderType.Harvest, 2) to "2 harvests started.",
        group(ReminderType.Thin, 2) to "2 plantings thinned.",
        group(ReminderType.Fertilize, 2) to "2 plantings fertilized.",
        group(ReminderType.Custom, 2, "Water") to "Water marked done for 2 plantings.",
    )

    private fun switchSamples() = listOf(
        typeSwitch(R.plurals.reminder_message_type_on, 2) to "Thin reminders are on. 2 reminders added.",
        typeSwitch(R.plurals.reminder_message_type_off, 2) to "Thin reminders are off. 2 reminders hidden.",
        text(R.string.reminder_message_type_on_none, thin) to "Thin reminders are on.",
        text(R.string.reminder_message_type_off_none, thin) to "Thin reminders are off.",
    )
}
