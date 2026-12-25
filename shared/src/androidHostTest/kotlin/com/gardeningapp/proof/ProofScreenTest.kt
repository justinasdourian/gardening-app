package com.gardeningapp.proof

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProofScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the screen reads shared text, plurals and fonts`() {
        compose.setContent { ProofScreen(bedName = "Back fence", onSave = {}, onNotify = {}) }

        compose.onNodeWithText("My garden").assertIsDisplayed()
        compose.onNodeWithText("1,200 plants").assertIsDisplayed()
        compose.onNodeWithText("Turn on").assertIsDisplayed()
    }
}
