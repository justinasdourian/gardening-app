package com.gardeningapp.ui.scan

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ScanScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<String>()

    private fun show(step: ScanStep, thumbnails: ScanThumbnails = ScanThumbnails(), isHoldingStill: Boolean = false) {
        composeRule.setContent {
            GardenTheme {
                ScanScreen(
                    step = step,
                    thumbnails = thumbnails,
                    isShutterEnabled = true,
                    isFlashOn = false,
                    onShutter = { events += "shutter" },
                    onFlashToggle = { events += "flash" },
                    onRetake = { events += "retake $it" },
                    onRetry = { events += "retry" },
                    onTypeIn = { events += "type" },
                    onClose = { events += "close" },
                    preview = { Box(it) },
                    isHoldingStill = isHoldingStill,
                )
            }
        }
    }

    @Test
    fun `the front is asked for first`() {
        show(ScanStep.Capturing(PacketSide.Front))

        composeRule.onNodeWithText("Front of the packet").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Photo 1 of 2").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Take photo").performClick()
        composeRule.onNodeWithContentDescription("Flash").performClick()
        composeRule.onNodeWithContentDescription("Close").performClick()

        assertEquals(listOf("shutter", "flash", "close"), events)
    }

    @Test
    fun `on the back the front photo can be retaken`() {
        val photo = Bitmap.createBitmap(48, 66, Bitmap.Config.ARGB_8888)
        show(ScanStep.Capturing(PacketSide.Back), ScanThumbnails(front = photo.asImageBitmap()))

        composeRule.onNodeWithText("Back of the packet").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Retake front photo").performClick()

        assertEquals(listOf("retake Front"), events)
    }

    @Test
    fun `while reading, both photos are shown`() {
        val photo = Bitmap.createBitmap(48, 66, Bitmap.Config.ARGB_8888)
        show(ScanStep.Reading, ScanThumbnails(front = photo.asImageBitmap(), back = photo.asImageBitmap()))

        composeRule.onNodeWithContentDescription("Retake front photo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Retake back photo").assertIsDisplayed()
    }

    @Test
    fun `between the shutter and the picture the gardener is asked to hold still`() {
        show(ScanStep.Capturing(PacketSide.Front), isHoldingStill = true)

        composeRule.onNodeWithText("Hold still…").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w448dp-h998dp")
    fun `the frame fills most of the preview, shaped like a packet`() {
        show(ScanStep.Capturing(PacketSide.Front))

        val frame = composeRule.onNodeWithTag(FRAME_TAG).getUnclippedBoundsInRoot()

        assertTrue(frame.width >= 448.dp * 0.8f, "Frame is only ${frame.width} wide")
        assertEquals(0.72f, frame.width / frame.height, absoluteTolerance = 0.01f)
    }

    @Test
    fun `while reading the shutter is off`() {
        show(ScanStep.Reading)

        composeRule.onNodeWithText("Reading the packet…").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Take photo").assertIsNotEnabled()
    }

    @Test
    fun `an unreadable packet offers another try or typing`() {
        show(ScanStep.NothingRead)

        composeRule.onNodeWithText("Couldn’t read this packet").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").assertIsEnabled().performClick()
        composeRule.onNodeWithText("Type it in").performClick()

        assertEquals(listOf("retry", "type"), events)
    }

    @Test
    fun `a declined camera offers Settings or typing`() {
        composeRule.setContent {
            GardenTheme {
                ScanPermissionScreen(
                    onOpenSettings = { events += "settings" },
                    onTypeIn = { events += "type" },
                    onClose = {},
                )
            }
        }

        composeRule.onNodeWithText("Turn on the camera to scan").assertIsDisplayed()
        composeRule.onNodeWithText("Open Settings").performClick()
        composeRule.onNodeWithText("Type it in").performClick()

        assertEquals(listOf("settings", "type"), events)
    }
}
