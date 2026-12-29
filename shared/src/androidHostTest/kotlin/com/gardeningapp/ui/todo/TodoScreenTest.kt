package com.gardeningapp.ui.todo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.plus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp")
class TodoScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state = TodoPreviewData.state

    private fun line(isGroup: Boolean) = state.sections.flatMap { it.lines }.first { it.isGroup == isGroup }

    private fun show(state: TodoUiState, callbacks: TodoCallbacks = TodoCallbacks.None) {
        composeRule.setContent { GardenTheme { TodoScreen(state, callbacks) } }
    }

    @Test
    fun `Earlier has the button that clears it`() {
        var cleared = false
        show(state, TodoCallbacks.None.copy(onClearEarlier = { cleared = true }))

        composeRule.onNodeWithText("Clear reminders").performClick()

        assertEquals(true, cleared)
        composeRule.onNodeWithText("Add a harvest date for Shishito Pepper").assertIsDisplayed()
    }

    @Test
    fun `an open line finishes, edits and deletes its reminder`() {
        val single = line(isGroup = false)
        val id = single.entries.single().reminder.id
        val asked = mutableListOf<String>()
        val callbacks = TodoCallbacks.None.copy(
            onFinish = { asked += "finish $it" },
            onEdit = { asked += "edit $it" },
            onDelete = { asked += "delete $it" },
        )
        show(state.copy(openKey = single.key), callbacks)

        composeRule.onNodeWithContentDescription("Done: Music Garlic").performClick()
        composeRule.onNodeWithContentDescription("Edit: Music Garlic").performClick()
        composeRule.onNodeWithContentDescription("Delete: Music Garlic").performClick()

        assertEquals(listOf("finish $id", "edit $id", "delete $id"), asked)
    }

    @Test
    fun `the main action of an open line has its own row`() = assertMainActionHasItsOwnRow(fontScale = 1f)

    @Test
    fun `at large text the main action of an open line has its own row`() = assertMainActionHasItsOwnRow(fontScale = 2f)

    private fun assertMainActionHasItsOwnRow(fontScale: Float) {
        val single = line(isGroup = false)
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                GardenTheme { TodoScreen(state.copy(openKey = single.key), TodoCallbacks.None) }
            }
        }

        val done = composeRule.onNodeWithContentDescription("Done: Music Garlic").getBoundsInRoot()
        val edit = composeRule.onNodeWithContentDescription("Edit: Music Garlic").getBoundsInRoot()

        assertTrue(edit.top - done.bottom >= 8.dp)
        assertTrue(done.width > edit.width * 2)
    }

    @Test
    fun `a line in another year leaves the year to the section heading`() {
        val entry = line(isGroup = false).entries.single()
        val date = TodoPreviewData.today.plus(1, DateTimeUnit.YEAR)
        val sections = todoSections(listOf(entry.copy(date = date)), TodoPreviewData.today, DayOfWeek.SUNDAY)

        show(state.copy(sections = sections))

        composeRule.onNodeWithText(date.toShortDate(withYear = false), useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText(date.toShortDate(withYear = true), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `a group counts what is ticked and can't mark nothing`() {
        val group = line(isGroup = true)
        show(state.copy(openKey = group.key, unticked = group.entries.map { it.reminder.id }.toSet()))

        composeRule.onNodeWithText("Fertilize 2 plantings").assertIsDisplayed()
        composeRule.onNodeWithText("Mark 0 done").assertIsNotEnabled()
    }

    @Test
    fun `with no plantings it explains and points to the garden`() {
        var left = false
        show(
            TodoUiState(isLoaded = true, today = TodoPreviewData.today),
            TodoCallbacks.None.copy(onGoToGarden = { left = true }),
        )

        composeRule.onNodeWithText("Go to garden").performClick()

        assertEquals(true, left)
    }

    @Test
    fun `with plantings and nothing to do it says how to add one`() {
        show(TodoUiState(isLoaded = true, today = TodoPreviewData.today, hasPlantings = true))

        composeRule.onNodeWithText("No reminders right now. To add one, open a planting.").assertIsDisplayed()
    }

    @Test
    fun `an empty calendar day says so`() {
        show(state.copy(view = TodoView.Calendar))

        composeRule.onNodeWithText("No reminders this day.").assertExists()
    }
}
