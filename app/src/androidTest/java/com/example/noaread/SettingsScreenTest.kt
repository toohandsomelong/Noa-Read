package com.example.noaread

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.noaread.ui.theme.NoaReadTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun setScreen(
        state: ReaderUiState,
        onBack: () -> Unit = {},
        onTestVoice: () -> Unit = {},
        onSpeedSelected: (Int) -> Unit = {},
        onInstallVoice: () -> Unit = {},
    ) {
        rule.setContent {
            NoaReadTheme(dynamicColor = false) {
                SettingsScreen(
                    state = state,
                    onBack = onBack,
                    onTestVoice = onTestVoice,
                    onSpeedSelected = onSpeedSelected,
                    onInstallVoice = onInstallVoice,
                )
            }
        }
    }

    private fun settings(
        voiceStatus: VoiceStatus = VoiceStatus.Ready,
        speed: Int = 1,
    ) = ReaderUiState(screen = Screen.Settings, voiceStatus = voiceStatus, speed = speed)

    @Test
    fun readyVoiceShowsStatusAndTestButtonOnly() {
        setScreen(settings(voiceStatus = VoiceStatus.Ready))

        rule.onNodeWithText("Đã có (vi-VN)").assertIsDisplayed()
        rule.onNodeWithTag("test_voice").assertIsDisplayed()
        rule.onNodeWithTag("install_voice").assertDoesNotExist()
    }

    @Test
    fun missingVoiceShowsInstallButtonAndDisablesTest() {
        setScreen(settings(voiceStatus = VoiceStatus.Missing))

        rule.onNodeWithText("Chưa có (vi-VN)").assertIsDisplayed()
        rule.onNodeWithTag("install_voice").assertIsDisplayed()
        rule.onNodeWithTag("test_voice").assertIsNotEnabled()
    }

    @Test
    fun unknownVoiceShowsChecking() {
        setScreen(settings(voiceStatus = VoiceStatus.Unknown))

        rule.onNodeWithText("Đang kiểm tra...").assertIsDisplayed()
    }

    @Test
    fun testVoiceButtonInvokes() {
        var tests = 0
        setScreen(settings(voiceStatus = VoiceStatus.Ready), onTestVoice = { tests++ })

        rule.onNodeWithTag("test_voice").performClick()

        assertEquals(1, tests)
    }

    @Test
    fun installVoiceButtonInvokes() {
        var installs = 0
        setScreen(settings(voiceStatus = VoiceStatus.Missing), onInstallVoice = { installs++ })

        rule.onNodeWithTag("install_voice").performClick()

        assertEquals(1, installs)
    }

    @Test
    fun speedRowInvokesSelectedIndex() {
        val selected = mutableListOf<Int>()
        setScreen(settings(speed = 1), onSpeedSelected = { selected += it })

        rule.onNodeWithText("Chậm").performClick()
        rule.onNodeWithText("Nhanh").performClick()

        assertEquals(listOf(0, 2), selected)
    }

    @Test
    fun currentSpeedIsMarkedSelected() {
        setScreen(settings(speed = 2))

        rule.onNodeWithText("Nhanh").assertIsSelected()
    }

    @Test
    fun backInvokes() {
        var backs = 0
        setScreen(settings(), onBack = { backs++ })

        rule.onNodeWithTag("back").performClick()

        assertEquals(1, backs)
    }
}
