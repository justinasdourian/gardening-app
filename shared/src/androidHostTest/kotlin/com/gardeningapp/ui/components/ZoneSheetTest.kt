package com.gardeningapp.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class ZoneSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val picked = mutableListOf<String>()
    private var form by mutableStateOf(ZoneFormState())

    private fun show() {
        composeRule.setContent {
            GardenTheme {
                ZoneSheet(
                    title = "Suggest timing",
                    buttonText = "Get suggestions",
                    form = form,
                    callbacks = ZoneCallbacks.None.copy(onPick = { picked += it }),
                )
            }
        }
    }

    @Test
    fun `without a zone it can't be saved, and an unknown ZIP code says so`() {
        show()

        composeRule.onNodeWithText("Used to find your zone.").assertIsDisplayed()
        composeRule.onNodeWithText("Get suggestions").assertIsNotEnabled()

        form = ZoneFormState(zipCode = "00000", isZipUnknown = true)

        composeRule.onNodeWithText("Couldn’t find that ZIP code.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Pick your zone").assertIsDisplayed()
    }

    @Test
    fun `a found zone says how cold it gets and can be saved`() {
        form = ZoneFormState(zipCode = "37206", zone = "7b")
        show()

        composeRule.onNodeWithText("Zone 7b").assertIsDisplayed()
        composeRule.onNodeWithText("Coldest winter nights around 5 to 10°F").assertIsDisplayed()
        composeRule.onNodeWithText("Change zone").assertIsDisplayed()
        composeRule.onNodeWithText("Get suggestions").assertIsEnabled()
    }

    @Test
    fun `picking from the list hands back the zone`() {
        form = ZoneFormState(zone = "7b", isPicking = true)
        show()

        composeRule.onNodeWithText("8a", substring = true).performClick()

        assertEquals(listOf("8a"), picked)
    }

    @Test
    @Config(qualifiers = "w375dp-h667dp", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `at large text the button stays in reach`() {
        form = ZoneFormState(zipCode = "37206", zone = "7b")
        show()

        composeRule.onNodeWithText("Get suggestions").assertIsDisplayed()
    }
}
