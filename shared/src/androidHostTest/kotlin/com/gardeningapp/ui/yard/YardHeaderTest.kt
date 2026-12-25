package com.gardeningapp.ui.yard

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.view.WindowCompat
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class YardHeaderTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(YardPreviewData.state)
    private var isShown by mutableStateOf(true)

    @Test
    fun `status bar icons are white only while the red header is showing`() {
        composeRule.setContent {
            GardenTheme {
                if (isShown) YardHeader(state, onDoneClick = {})
            }
        }
        assertFalse(hasDarkStatusBarIcons())

        state = state.copy(mode = YardMode.Editing(bedId = 2))
        assertTrue(hasDarkStatusBarIcons())

        state = YardPreviewData.state
        assertFalse(hasDarkStatusBarIcons())

        isShown = false
        assertTrue(hasDarkStatusBarIcons())
    }

    private fun hasDarkStatusBarIcons(): Boolean {
        composeRule.waitForIdle()
        val window = composeRule.activity.window
        return WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars
    }
}
