package com.gardeningapp.ui.yard

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.todo.NextReminder
import com.gardeningapp.ui.todo.TodoPreviewData
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class NextReminderBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the bar reads the week's count and the next reminder, and opens To do`() {
        val entry = TodoPreviewData.state.sections.first().lines.first().entries.first()
        var opened = false
        composeRule.setContent {
            GardenTheme {
                NextReminderBar(
                    NextReminder(entry, thisWeek = 2, isThisWeek = true, plantingCount = 1),
                    TodoPreviewData.today,
                    onClick = { opened = true },
                )
            }
        }

        composeRule
            .onNodeWithContentDescription("2 reminders this week. Next: Today, Fertilize Music Garlic.")
            .performClick()

        assertEquals(true, opened)
    }

    @Test
    @Config(qualifiers = "w375dp-h667dp", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `at the largest text the bar keeps to the reminder itself`() {
        val entry = TodoPreviewData.state.sections.first().lines.first().entries.first()
        composeRule.setContent {
            GardenTheme {
                NextReminderBar(
                    NextReminder(entry, thisWeek = 2, isThisWeek = true, plantingCount = 1),
                    TodoPreviewData.today,
                    onClick = {},
                )
            }
        }

        val bar = composeRule.onNodeWithContentDescription("2 reminders this week", substring = true)

        assertTrue(bar.getUnclippedBoundsInRoot().height < 130.dp)
    }
}
