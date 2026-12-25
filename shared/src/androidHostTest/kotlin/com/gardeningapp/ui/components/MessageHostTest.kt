package com.gardeningapp.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.gardeningapp.data.GardenUndo
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.allPluralStringResources
import com.gardeningapp.shared.resources.allStringResources
import com.gardeningapp.shared.resources.error_add_bed_failed
import com.gardeningapp.shared.resources.error_areas_overlap
import com.gardeningapp.shared.resources.error_move_failed
import com.gardeningapp.shared.resources.error_resize_failed
import com.gardeningapp.shared.resources.message_add_bed_tip
import com.gardeningapp.shared.resources.message_areas_overlap
import com.gardeningapp.shared.resources.message_bed_added
import com.gardeningapp.shared.resources.message_bed_overlap
import com.gardeningapp.shared.resources.message_bed_removed
import com.gardeningapp.shared.resources.message_clear_undone
import com.gardeningapp.shared.resources.message_crop_added
import com.gardeningapp.shared.resources.message_crop_cleared
import com.gardeningapp.shared.resources.message_harvest_deleted
import com.gardeningapp.shared.resources.message_harvest_logged
import com.gardeningapp.shared.resources.message_harvest_start_updated
import com.gardeningapp.shared.resources.message_harvest_updated
import com.gardeningapp.shared.resources.message_no_room_to_rotate
import com.gardeningapp.shared.resources.reminder_message_added
import com.gardeningapp.shared.resources.reminder_message_cleared
import com.gardeningapp.shared.resources.reminder_message_deleted
import com.gardeningapp.shared.resources.reminder_message_done
import com.gardeningapp.shared.resources.reminder_message_harvest_deleted
import com.gardeningapp.shared.resources.reminder_message_harvest_started
import com.gardeningapp.shared.resources.reminder_message_harvest_updated
import com.gardeningapp.shared.resources.reminder_message_moved
import com.gardeningapp.shared.resources.reminder_message_not_done
import com.gardeningapp.shared.resources.reminder_message_plan_canceled
import com.gardeningapp.shared.resources.reminder_message_plan_moved
import com.gardeningapp.shared.resources.reminder_message_planted
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.shared.resources.reminder_message_skipped_last
import com.gardeningapp.shared.resources.reminder_message_type_off_none
import com.gardeningapp.shared.resources.reminder_message_type_on_none
import com.gardeningapp.shared.resources.reminder_message_undo_failed
import com.gardeningapp.shared.resources.reminder_message_updated
import com.gardeningapp.shared.resources.reminder_type_thin
import com.gardeningapp.ui.reminders.groupDoneMessage
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val Today: LocalDate = LocalDate(2026, 4, 1)

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-rUS")
class MessageHostTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var message by mutableStateOf<Message?>(null)

    private val undo = GardenUndo.NOTHING
    private val thin = MessageArg.Text(Res.string.reminder_type_thin)
    private val date = LocalDate(2026, 4, 5)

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
    fun `every message the app can show renders with its arguments`() {
        val samples = samples()
        show()

        samples.forEach { (shown, text) -> assertShows(shown, text) }

        assertEquals(messageResources(), samples.map { (shown, _) -> shown.resource() }.toSet())
    }

    private fun Message.resource(): Any = requireNotNull(pluralsRes ?: textRes)

    /** Every string and plural named like a message, less the errors that are shown inline instead. */
    private fun messageResources(): Set<Any> {
        val inline = setOf("error_notes_save_failed", "error_save_failed", "error_bed_name_taken") +
            setOf("error_cancel_plan_failed", "error_clear_failed")
        return (Res.allStringResources + Res.allPluralStringResources)
            .filterKeys { name -> listOf("message_", "reminder_message_", "error_").any(name::startsWith) }
            .filterKeys { it !in inline }
            .values
            .toSet()
    }

    private fun text(textRes: StringResource, vararg args: Any) = Message(textRes, args.toList(), undo)

    private fun samples(): List<Pair<Message, String>> =
        gardenSamples() + reminderSamples() + groupSamples() + switchSamples()

    private fun gardenSamples() = listOf(
        text(Res.string.message_add_bed_tip) to "To add a bed, press and hold open ground.",
        text(Res.string.message_bed_added, "Bed 1") to "Bed 1 added.",
        text(Res.string.message_bed_overlap) to "Beds can’t overlap.",
        text(Res.string.message_areas_overlap) to "Plantings can’t overlap.",
        text(Res.string.message_clear_undone, "Music Garlic") to "Music Garlic put back in the garden.",
        text(Res.string.message_bed_removed, "Bed 1") to "Bed 1 removed.",
        text(Res.string.message_no_room_to_rotate) to "No room to rotate here.",
        text(Res.string.message_crop_cleared, "Tomato") to "Tomato cleared.",
        text(Res.string.message_crop_added, "Tomato") to "Tomato added.",
        text(Res.string.message_harvest_logged) to "Harvest logged.",
        text(Res.string.message_harvest_updated) to "Harvest updated.",
        text(Res.string.message_harvest_deleted) to "Harvest deleted.",
        text(Res.string.message_harvest_start_updated) to "Harvest start date updated.",
        text(Res.string.error_areas_overlap) to
            "Plantings can’t overlap. Move it to open ground, or make it smaller.",
        text(Res.string.error_add_bed_failed) to "Couldn’t add the bed. Check the name and try again.",
        text(Res.string.error_resize_failed, "Tomato") to "Couldn’t change the size of the Tomato. Try again.",
        text(Res.string.error_move_failed, "Tomato") to "Couldn’t move the Tomato. Try again.",
    )

    private fun reminderSamples() = listOf(
        text(Res.string.reminder_message_done, thin) to "Thin marked done.",
        text(Res.string.reminder_message_planted, "Tomato") to "Tomato planted.",
        text(Res.string.reminder_message_harvest_started) to "Harvest started.",
        text(Res.string.reminder_message_moved, thin, MessageArg.DaysAfterPlanting(21, isSown = true)) to
            "Thin moved to 21 days after sowing.",
        text(Res.string.reminder_message_plan_moved, "Tomato", date) to "Tomato moved to Sun, Apr 5.",
        text(Res.string.reminder_message_updated, thin) to "Thin updated.",
        text(Res.string.reminder_message_harvest_updated) to "Harvest reminder updated.",
        text(Res.string.reminder_message_added, "Water", MessageArg.DaysAfterPlanting(1, isSown = false)) to
            "Water added for 1 day after planting.",
        text(Res.string.reminder_message_skipped_last, "Water", LocalDate(2027, 4, 5)) to
            "Water skipped for Mon, Apr 5, 2027.",
        text(Res.string.reminder_message_deleted, thin) to "Thin deleted.",
        text(Res.string.reminder_message_harvest_deleted) to "Harvest reminder deleted.",
        text(Res.string.reminder_message_not_done, thin) to "Thin marked not done.",
        text(Res.string.reminder_message_plan_canceled, "Tomato") to "Plan for Tomato canceled.",
        text(Res.string.reminder_message_undo_failed, "Tomato") to
            "There’s no room to bring Tomato back. Add it again on open ground.",
        text(Res.string.reminder_message_save_failed) to "Couldn’t save your change. Try again.",
        text(Res.string.reminder_message_cleared) to "Earlier reminders cleared.",
    )

    private fun groupSamples() = listOf(
        group(ReminderType.Plant, 2) to "2 crops planted.",
        group(ReminderType.Harvest, 2) to "2 harvests started.",
        group(ReminderType.Thin, 2) to "2 plantings thinned.",
        group(ReminderType.Fertilize, 2) to "2 plantings fertilized.",
        group(ReminderType.Custom, 2, "Water") to "Water marked done for 2 plantings.",
    )

    private fun switchSamples() = listOf(
        text(Res.string.reminder_message_type_on_none, thin) to "Thin reminders are on.",
        text(Res.string.reminder_message_type_off_none, thin) to "Thin reminders are off.",
    )
}
