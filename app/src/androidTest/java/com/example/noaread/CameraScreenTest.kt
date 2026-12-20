package com.example.noaread

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.noaread.ui.theme.NoaReadTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CameraScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun setOverlay(
        processing: Boolean = false,
        torchOn: Boolean = false,
        onShutter: () -> Unit = {},
        onToggleTorch: () -> Unit = {},
        onOpenSettings: () -> Unit = {},
        onPick: () -> Unit = {},
    ) {
        rule.setContent {
            NoaReadTheme(dynamicColor = false) {
                CameraOverlay(
                    processing = processing,
                    torchOn = torchOn,
                    onShutter = onShutter,
                    onToggleTorch = onToggleTorch,
                    onOpenSettings = onOpenSettings,
                    onPick = onPick,
                )
            }
        }
    }

    @Test
    fun allControlsArePresent() {
        setOverlay()

        rule.onNodeWithContentDescription("Chụp ảnh").assertIsDisplayed()
        rule.onNodeWithContentDescription("Đèn pin").assertIsDisplayed()
        rule.onNodeWithContentDescription("Cài đặt").assertIsDisplayed()
        rule.onNodeWithContentDescription("Chọn ảnh").assertIsDisplayed()
        rule.onNodeWithTag("progress").assertDoesNotExist()
    }

    @Test
    fun shutterInvokesCapture() {
        var captures = 0
        setOverlay(onShutter = { captures++ })

        rule.onNodeWithTag("shutter").performClick()

        assertEquals(1, captures)
    }

    @Test
    fun torchInvokesToggle() {
        var toggles = 0
        setOverlay(onToggleTorch = { toggles++ })

        rule.onNodeWithTag("torch").performClick()

        assertEquals(1, toggles)
    }

    @Test
    fun settingsInvokesOpenSettings() {
        var opens = 0
        setOverlay(onOpenSettings = { opens++ })

        rule.onNodeWithTag("settings").performClick()

        assertEquals(1, opens)
    }

    @Test
    fun galleryInvokesPicker() {
        var picks = 0
        setOverlay(onPick = { picks++ })

        rule.onNodeWithTag("gallery").performClick()

        assertEquals(1, picks)
    }

    @Test
    fun processingShowsProgressAndDisablesShutter() {
        setOverlay(processing = true)

        rule.onNodeWithTag("progress").assertIsDisplayed()
        rule.onNodeWithTag("shutter").assertIsNotEnabled()
    }
}
