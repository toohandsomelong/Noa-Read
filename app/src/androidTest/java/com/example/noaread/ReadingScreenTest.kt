package com.example.noaread

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.example.noaread.ui.theme.NoaReadTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ReadingScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val lines = listOf(
        OcrLine("Câu một.", 100, 100, 900, 180),
        OcrLine("Câu hai.", 100, 250, 900, 330),
        OcrLine("Câu ba.", 100, 400, 900, 480),
    )

    private fun readerState(
        ocrLines: List<OcrLine> = lines,
        selected: Int = 0,
        speaking: Boolean = false,
    ) = ReaderUiState(
        screen = Screen.Reading,
        imageWidth = 1000,
        imageHeight = 1000,
        lines = ocrLines,
        selected = selected,
        speaking = speaking,
    )

    private fun setScreen(
        state: ReaderUiState,
        onStep: (Int) -> Unit = {},
        onSelect: (Int) -> Unit = {},
        onToggleSpeak: () -> Unit = {},
        onBack: () -> Unit = {},
    ) {
        rule.setContent {
            NoaReadTheme(dynamicColor = false) {
                ReadingScreen(
                    state = state,
                    onStep = onStep,
                    onSelect = onSelect,
                    onToggleSpeak = onToggleSpeak,
                    onBack = onBack,
                )
            }
        }
    }

    @Test
    fun showsHighlightForFirstLineAndBoxesForTheRest() {
        setScreen(readerState())

        rule.onNodeWithTag("selected_line").assertIsDisplayed()
        rule.onAllNodesWithTag("line").assertCountEquals(2)
        rule.onNodeWithTag("speak").assertIsDisplayed()
        rule.onNodeWithTag("back").assertIsDisplayed()
    }

    @Test
    fun highlightFollowsSelectedIndex() {
        setScreen(readerState(selected = 2))

        rule.onNodeWithTag("selected_line").assertIsDisplayed()
        rule.onAllNodesWithTag("line").assertCountEquals(2)
    }

    @Test
    fun swipeLeftRequestsNextLine() {
        val steps = mutableListOf<Int>()
        setScreen(readerState(), onStep = { steps += it })

        rule.onNodeWithTag("photo").performTouchInput { swipeLeft() }
        rule.waitForIdle()

        assertEquals(listOf(1), steps)
    }

    @Test
    fun swipeRightRequestsPreviousLine() {
        val steps = mutableListOf<Int>()
        setScreen(readerState(selected = 1), onStep = { steps += it })

        rule.onNodeWithTag("photo").performTouchInput { swipeRight() }
        rule.waitForIdle()

        assertEquals(listOf(-1), steps)
    }

    @Test
    fun tappingAnotherLineSelectsItsIndex() {
        val selected = mutableListOf<Int>()
        setScreen(readerState(), onSelect = { selected += it })

        rule.onAllNodesWithTag("line")[1].performClick()
        rule.waitForIdle()

        assertEquals(listOf(2), selected)
    }

    @Test
    fun speakerButtonShowsSpeakAndInvokesToggle() {
        var toggles = 0
        setScreen(readerState(speaking = false), onToggleSpeak = { toggles++ })

        rule.onNodeWithContentDescription("Đọc").assertIsDisplayed()
        rule.onNodeWithTag("speak").performClick()

        assertEquals(1, toggles)
    }

    @Test
    fun speakerButtonShowsStopWhileSpeakingAndInvokesToggle() {
        var toggles = 0
        setScreen(readerState(speaking = true), onToggleSpeak = { toggles++ })

        rule.onNodeWithContentDescription("Dừng").assertIsDisplayed()
        rule.onNodeWithTag("speak").performClick()

        assertEquals(1, toggles)
    }

    @Test
    fun backArrowInvokesBack() {
        var backs = 0
        setScreen(readerState(), onBack = { backs++ })

        rule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(1, backs)
        assertTrue(backs == 1)
    }

    @Test
    fun emptyResultShowsNoTextMessage() {
        setScreen(readerState(ocrLines = emptyList()))

        rule.onNodeWithTag("no_text").assertIsDisplayed()
        rule.onNodeWithText(ReaderViewModel.NO_TEXT).assertIsDisplayed()
        rule.onAllNodesWithTag("line").assertCountEquals(0)
        rule.onAllNodesWithTag("selected_line").assertCountEquals(0)
    }
}
