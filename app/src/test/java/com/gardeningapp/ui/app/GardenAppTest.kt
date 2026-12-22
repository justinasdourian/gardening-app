package com.gardeningapp.ui.app

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

    private fun show(isBarHidden: Boolean = false) {
        composeRule.setContent {
            GardenTheme {
                GardenApp(
                    seeds = { onTabBarHiddenChange, requestedEditId, onRequestClear ->
                        requestedEditId?.let {
                            LaunchedEffect(it) {
                                requests += it
                                onRequestClear()
                            }
                        }
                        Text("Packets", modifier = Modifier.clickable { onTabBarHiddenChange(true) })
                    },
                    garden = { onTabBarHiddenChange, onOpenTodo ->
                        val taps = rememberSaveable { mutableIntStateOf(0) }
                        Text(
                            text = "Map ${taps.intValue}",
                            modifier = Modifier.clickable {
                                taps.intValue++
                                onTabBarHiddenChange(isBarHidden)
                            },
                        )
                    },
                    todo = { onGoToGarden ->
                        Text("Reminders", modifier = Modifier.clickable(onClick = onGoToGarden))
                    },
                    history = { _, onEditPacket ->
                        Text("Past crops", modifier = Modifier.clickable { onEditPacket(7) })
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
}
