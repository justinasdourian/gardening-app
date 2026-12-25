package com.gardeningapp.ui.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.gardeningapp.ui.components.HideTabBarWhile
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GardenAppTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val requests = mutableListOf<Long>()

    private fun show(isBarHidden: Boolean = false, isOpening: () -> Boolean = { false }) {
        composeRule.setContent {
            GardenTheme {
                GardenApp(
                    isOpeningPlanting = isOpening(),
                    seeds = { onTabBarHiddenProvide, requestedEditId, onRequestClear ->
                        requestedEditId?.let {
                            LaunchedEffect(it) {
                                requests += it
                                onRequestClear()
                            }
                        }
                        var isFormOpen by remember { mutableStateOf(false) }
                        HideTabBarWhile(onTabBarHiddenProvide) { isFormOpen }
                        Text("Packets", modifier = Modifier.clickable { isFormOpen = true })
                    },
                    garden = { onTabBarHiddenProvide, onOpenTodo, onOpenSettings ->
                        val taps = rememberSaveable { mutableIntStateOf(0) }
                        var isTrayOpen by remember { mutableStateOf(false) }
                        HideTabBarWhile(onTabBarHiddenProvide) { isTrayOpen }
                        Text(
                            text = "Map ${taps.intValue}",
                            modifier = Modifier.clickable {
                                taps.intValue++
                                isTrayOpen = isBarHidden
                            },
                        )
                    },
                    todo = { onGoToGarden, onOpenSettings ->
                        val gestures = Modifier.combinedClickable(onClick = onGoToGarden, onLongClick = onOpenSettings)
                        Text("Reminders", modifier = gestures)
                    },
                    history = { _, onEditPacket ->
                        Text("Past crops", modifier = Modifier.clickable { onEditPacket(7) })
                    },
                    settings = { onClose ->
                        Text("Settings page", modifier = Modifier.clickable(onClick = onClose))
                    },
                )
            }
        }
    }

    @Test
    fun `the garden keeps its saved state while History is open`() {
        show()
        composeRule.onNodeWithText("Map 0").performClick()

        composeRule.onNodeWithText("History").performClick()
        composeRule.onNodeWithText("Past crops").assertIsDisplayed()
        composeRule.onNodeWithText("Garden").performClick()

        composeRule.onNodeWithText("Map 1").assertIsDisplayed()
    }

    @Test
    fun `the tab bar hides when the garden asks`() {
        show(isBarHidden = true)

        composeRule.onNodeWithText("Map 0").performClick()

        composeRule.onNodeWithText("History").assertDoesNotExist()
    }

    @Test
    fun `the app opens on the garden, with seeds first and history last`() {
        show()

        composeRule.onNodeWithText("Map 0").assertIsDisplayed()
        val labels = GardenTab.entries.map { it.name }
        assertEquals(listOf("Seeds", "Garden", "Todo", "History"), labels)
    }

    @Test
    fun `the tab bar hides while the seeds form is open`() {
        show()
        composeRule.onNodeWithText("Seeds").performClick()

        composeRule.onNodeWithText("Packets").performClick()

        composeRule.onNodeWithText("History").assertDoesNotExist()
    }

    @Test
    fun `a packet asked for from History opens on the Seeds tab, once`() {
        show()
        composeRule.onNodeWithText("History").performClick()

        composeRule.onNodeWithText("Past crops").performClick()

        composeRule.onNodeWithText("Packets").assertIsDisplayed()
        composeRule.onNodeWithText("Garden").performClick()
        composeRule.onNodeWithText("Seeds").performClick()
        assertEquals(listOf(7L), requests)
    }

    @Test
    fun `the To do tab opens from the bar of tabs and can send her to the garden`() {
        show()

        composeRule.onNodeWithText("To do").performClick()
        composeRule.onNodeWithText("Reminders").performClick()

        composeRule.onNodeWithText("Map 0").assertIsDisplayed()
    }

    @Test
    fun `Settings covers either tab and goes back to it`() {
        show()
        composeRule.onNodeWithText("To do").performClick()

        composeRule.onNodeWithText("Reminders").performTouchInput { longClick() }
        composeRule.onNodeWithText("History").assertDoesNotExist()
        composeRule.onNodeWithText("Settings page").performClick()

        composeRule.onNodeWithText("Reminders").assertIsDisplayed()
    }

    @Test
    fun `opening a planting brings the map forward from another tab`() {
        var isOpening by mutableStateOf(false)
        show(isOpening = { isOpening })
        composeRule.onNodeWithText("History").performClick()

        isOpening = true

        composeRule.onNodeWithText("Map 0").assertIsDisplayed()
    }
}
