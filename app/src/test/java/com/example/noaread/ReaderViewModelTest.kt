package com.example.noaread

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var ocr: FakeOcr
    private lateinit var speaker: FakeSpeaker
    private lateinit var store: FakeSpeedStore
    private lateinit var vm: ReaderViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        ocr = FakeOcr()
        speaker = FakeSpeaker()
        store = FakeSpeedStore()
        vm = ReaderViewModel(ocr, speaker, store, io = dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun line(text: String, top: Int = 0) = OcrLine(text, 10, top, 200, top + 40)

    private fun threeLines() {
        ocr.result = listOf(line("Câu một.", 0), line("Câu hai.", 50), line("Câu ba.", 100))
    }

    private fun load() {
        vm.onPhoto { FakePhoto() }
    }

    @Test
    fun photoShowsReadingScreenWithFirstLineSelected() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(Screen.Reading, state.screen)
        assertEquals(3, state.lines.size)
        assertEquals(0, state.selected)
        assertFalse(state.processing)
        assertFalse(state.speaking)
        assertEquals(1, ocr.calls)
    }

    @Test
    fun emptyOcrShowsNoTextState() = runTest(dispatcher) {
        ocr.result = emptyList()
        load()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(Screen.Reading, state.screen)
        assertTrue(state.lines.isEmpty())
    }

    @Test
    fun speakerReadsSelectedLineOnly() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()

        vm.onToggleSpeak()
        advanceUntilIdle()

        assertEquals(listOf("Câu một." to Speed.rate(1)), speaker.calls)
        assertTrue(vm.uiState.value.speaking)
    }

    @Test
    fun tappingSpeakerAgainStops() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()
        vm.onToggleSpeak()
        advanceUntilIdle()

        vm.onToggleSpeak()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.speaking)
        assertTrue(speaker.stopCount >= 1)
    }

    @Test
    fun utteranceFinishingClearsSpeaking() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()
        vm.onToggleSpeak()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.speaking)

        speaker.finish()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.speaking)
    }

    @Test
    fun steppingForwardSelectsNextLineAndSpeaksIt() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()

        vm.onStep(1)
        advanceUntilIdle()
        vm.onStep(1)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.selected)

        vm.onToggleSpeak()
        advanceUntilIdle()
        assertEquals("Câu ba.", speaker.calls.last().first)
    }

    @Test
    fun steppingDoesNotGoOutOfBounds() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()

        vm.onStep(-1)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.selected)

        repeat(10) { vm.onStep(1) }
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.selected)
    }

    @Test
    fun stepAndSelectDoNothingWhenNoLines() = runTest(dispatcher) {
        ocr.result = emptyList()
        load()
        advanceUntilIdle()

        vm.onStep(1)
        vm.onSelect(3)
        advanceUntilIdle()

        assertEquals(0, vm.uiState.value.selected)
    }

    @Test
    fun swipeWhileSpeakingStopsSpeech() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()
        vm.onToggleSpeak()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.speaking)

        vm.onStep(1)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.selected)
        assertFalse(vm.uiState.value.speaking)
        assertTrue(speaker.stopCount >= 1)
    }

    @Test
    fun selectingSameLineDoesNotStopSpeech() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()
        vm.onToggleSpeak()
        advanceUntilIdle()
        val stopsBefore = speaker.stopCount

        vm.onStep(0)
        vm.onSelect(0)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.speaking)
        assertEquals(stopsBefore, speaker.stopCount)
    }

    @Test
    fun tapOnLineSelectsIt() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()

        vm.onSelect(1)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.selected)
    }

    @Test
    fun speakingWithNoTextSpeaksNoTextMessage() = runTest(dispatcher) {
        ocr.result = emptyList()
        load()
        advanceUntilIdle()

        vm.onToggleSpeak()
        advanceUntilIdle()

        assertEquals(ReaderViewModel.NO_TEXT, speaker.calls.last().first)
    }

    @Test
    fun backWhileSpeakingStopsAndReturnsToCamera() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()
        vm.onToggleSpeak()
        advanceUntilIdle()

        vm.onBackToCamera()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(Screen.Camera, state.screen)
        assertFalse(state.speaking)
        assertTrue(state.lines.isEmpty())
        assertTrue(speaker.stopCount >= 1)
    }

    @Test
    fun newPhotoResetsSelection() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()
        vm.onStep(1)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.selected)

        load()
        advanceUntilIdle()

        assertEquals(Screen.Reading, vm.uiState.value.screen)
        assertEquals(0, vm.uiState.value.selected)
    }

    @Test
    fun ocrErrorStillOpensReadingWithNoLines() = runTest(dispatcher) {
        ocr.error = RuntimeException("boom")
        load()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(Screen.Reading, state.screen)
        assertTrue(state.lines.isEmpty())
        assertFalse(state.processing)
    }

    @Test
    fun failureToLoadPhotoGivesEmptyReading() = runTest(dispatcher) {
        vm.onPhoto { null }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(Screen.Reading, state.screen)
        assertTrue(state.lines.isEmpty())
        assertFalse(state.processing)
    }

    @Test
    fun backDuringOcrIgnoresLateResult() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        ocr.gate = gate
        ocr.result = listOf(line("Late."))
        load()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.processing)

        vm.onBackToCamera()
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(Screen.Camera, state.screen)
        assertTrue(state.lines.isEmpty())
        assertFalse(state.processing)
    }

    @Test
    fun secondPhotoIgnoredWhileProcessing() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        ocr.gate = gate
        ocr.result = listOf(line("One."))
        load()
        advanceUntilIdle()

        load()
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, ocr.calls)
    }

    @Test
    fun speedSelectionIsSavedAndUsedForSpeech() = runTest(dispatcher) {
        threeLines()
        vm.onSpeedSelected(0)
        advanceUntilIdle()
        assertEquals(0, store.speed)
        assertEquals(0, vm.uiState.value.speed)

        load()
        advanceUntilIdle()
        vm.onToggleSpeak()
        advanceUntilIdle()

        assertEquals("Câu một." to 0.75f, speaker.calls.last())
    }

    @Test
    fun testVoiceUsesSelectedSpeed() = runTest(dispatcher) {
        vm.onSpeedSelected(2)
        advanceUntilIdle()

        vm.onTestVoice()
        advanceUntilIdle()

        assertEquals(ReaderViewModel.TEST_SENTENCE to 1.0f, speaker.calls.last())
    }

    @Test
    fun voiceStatusFlowsIntoState() = runTest(dispatcher) {
        speaker.voiceStatus.value = VoiceStatus.Missing
        advanceUntilIdle()

        assertEquals(VoiceStatus.Missing, vm.uiState.value.voiceStatus)
    }

    @Test
    fun openingSettingsStopsSpeech() = runTest(dispatcher) {
        threeLines()
        load()
        advanceUntilIdle()
        vm.onToggleSpeak()
        advanceUntilIdle()

        vm.onOpenSettings()
        advanceUntilIdle()

        assertEquals(Screen.Settings, vm.uiState.value.screen)
        assertFalse(vm.uiState.value.speaking)

        vm.onSettingsBack()
        advanceUntilIdle()
        assertEquals(Screen.Camera, vm.uiState.value.screen)
    }

    @Test
    fun storedSpeedIsReadOnStart() {
        val store = FakeSpeedStore().apply { speed = 2 }
        val vm = ReaderViewModel(FakeOcr(), FakeSpeaker(), store, io = dispatcher)
        assertEquals(2, vm.uiState.value.speed)
    }

    private class FakePhoto : PhotoInput

    private class FakeOcr : OcrEngine {
        var result: List<OcrLine> = emptyList()
        var error: Exception? = null
        var gate: CompletableDeferred<Unit>? = null
        var calls = 0
        override suspend fun read(photo: PhotoInput): List<OcrLine> {
            calls++
            gate?.await()
            error?.let { throw it }
            return result
        }
    }

    private class FakeSpeaker : Speaker {
        override val isSpeaking = MutableStateFlow(false)
        override val voiceStatus = MutableStateFlow(VoiceStatus.Ready)
        val calls = mutableListOf<Pair<String, Float>>()
        var stopCount = 0
        override fun speak(text: String, rate: Float) {
            calls += text to rate
            isSpeaking.value = true
        }

        override fun stop() {
            stopCount++
            isSpeaking.value = false
        }

        override fun shutdown() {
            stopCount++
            isSpeaking.value = false
        }

        fun finish() {
            isSpeaking.value = false
        }
    }

    private class FakeSpeedStore : SpeedStore {
        override var speed: Int = 1
    }
}
