package com.gardeningapp.ui.scan

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.core.app.ActivityOptionsCompat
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

/** The camera route while the camera isn't allowed, which is all of it that runs without a camera. */
@RunWith(RobolectricTestRunner::class)
class ScanRouteTest : DatabaseTestBase() {
    @get:Rule
    val composeRule = createComposeRule()

    /** The system's permission request, which answers only when a test says so. */
    private val prompt = object : ActivityResultRegistry(), ActivityResultRegistryOwner {
        override val activityResultRegistry: ActivityResultRegistry get() = this
        var requestCode: Int? = null

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            this.requestCode = requestCode
        }
    }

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
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides prompt,
                LocalSoftwareKeyboardController provides keyboard,
            ) {
                GardenTheme { ScanRoute(onTypeIn = {}, viewModel = viewModel) }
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

        composeRule.runOnIdle { prompt.dispatchResult(requireNotNull(prompt.requestCode), false) }

        composeRule.onNodeWithText("Turn on the camera to scan").assertIsDisplayed()
    }

    @Test
    fun `opening the camera puts the keyboard away`() {
        show()

        assertTrue(isKeyboardHidden)
    }
}
