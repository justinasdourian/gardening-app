package com.gardeningapp.ui.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.scan.PacketReader
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The phone's permission question, which answers only when a test says so. */
private class AskingCamera : PhoneCamera {
    override val exists = true
    var answer: (Boolean) -> Unit = {}
        private set

    @Composable
    override fun rememberPermission(onAnswer: (Boolean) -> Unit): CameraPermission {
        val latest by rememberUpdatedState(onAnswer)
        return object : CameraPermission {
            override val isAllowed = false

            override fun ask() {
                answer = latest
            }

            override fun openSettings() = Unit
        }
    }

    @Composable
    override fun rememberCamera(): PacketCamera = error("No camera without permission")
}

/** The camera route while the camera isn't allowed, which is all of it that runs without a camera. */
@RunWith(RobolectricTestRunner::class)
class ScanRouteTest : DatabaseTestBase() {
    @get:Rule
    val composeRule = createComposeRule()

    private val camera = AskingCamera()

    private var isKeyboardHidden = false
    private val keyboard = object : SoftwareKeyboardController {
        override fun show() = Unit

        override fun hide() {
            isKeyboardHidden = true
        }
    }

    private fun show() {
        val viewModel = ScanViewModel(
            PacketReader { _, _ -> emptyList() },
            GardenRepository(db, preferences).crops,
            ::currentDate,
        )
        viewModel.start(isCameraAllowed = false)
        composeRule.setContent {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                GardenTheme { ScanRoute(camera = camera, viewModel = viewModel, onTypeIn = {}) }
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `nothing is explained while the system is still asking`() {
        show()

        composeRule.onNodeWithText("Turn on the camera to scan").assertDoesNotExist()
    }

    @Test
    fun `saying no brings up why the camera is wanted`() {
        show()

        composeRule.runOnIdle { camera.answer(false) }

        composeRule.onNodeWithText("Turn on the camera to scan").assertIsDisplayed()
    }

    @Test
    fun `opening the camera puts the keyboard away`() {
        show()

        assertTrue(isKeyboardHidden)
    }
}
