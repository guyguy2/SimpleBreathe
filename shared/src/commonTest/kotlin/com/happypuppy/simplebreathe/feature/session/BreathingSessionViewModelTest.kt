package com.happypuppy.simplebreathe.feature.session

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.happypuppy.simplebreathe.core.audio.AmbientSoundPlayer
import com.happypuppy.simplebreathe.core.audio.AudioCatalog
import com.happypuppy.simplebreathe.core.audio.AudioCuePlayer
import com.happypuppy.simplebreathe.core.audio.AudioFocusAction
import com.happypuppy.simplebreathe.core.audio.AudioFocusManager
import com.happypuppy.simplebreathe.core.audio.BreathingServiceBridge
import com.happypuppy.simplebreathe.core.audio.CueType
import com.happypuppy.simplebreathe.core.audio.PlaybackSessionController
import com.happypuppy.simplebreathe.core.haptics.HapticsController
import com.happypuppy.simplebreathe.core.time.MonotonicClock
import com.happypuppy.simplebreathe.data.local.dao.ExerciseDao
import com.happypuppy.simplebreathe.data.local.dao.SessionRecordDao
import com.happypuppy.simplebreathe.data.local.entity.ExerciseEntity
import com.happypuppy.simplebreathe.data.local.entity.SessionRecordEntity
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesStore
import com.happypuppy.simplebreathe.data.repository.ExerciseRepository
import com.happypuppy.simplebreathe.data.repository.ProgressRepository
import com.happypuppy.simplebreathe.domain.engine.SessionPhase
import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class BreathingSessionViewModelTest {

    private lateinit var testDispatcher: TestDispatcher

    @BeforeTest
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun secondStartSessionWithSameArgsPreservesActiveRunningState() = runTest(testDispatcher) {
        val harness = createHarness(
            preferences = UserPreferences(
                cueMode = CueMode.BELL,
                natureSoundId = AudioCatalog.TRACK_SOFT_RAIN,
                startInstantly = true,
            ),
        )
        try {
            harness.viewModel.startSession(exerciseId = 1L, cyclesOverride = -1)
            runCurrent()
            assertEquals(SessionPhase.INHALE, harness.viewModel.uiState.value.breathingState.phase)
            assertEquals(1, harness.viewModel.uiState.value.breathingState.currentCycle)

            harness.clock.advanceBy(4_000L)
            advanceTimeBy(4_020L)
            runCurrent()
            assertEquals(SessionPhase.EXHALE, harness.viewModel.uiState.value.breathingState.phase)
            assertEquals(4_000L, harness.viewModel.uiState.value.breathingState.elapsedActiveMs)

            val playbackStartsBefore = harness.playbackController.startCalls.size
            val ambientStartsBefore = harness.ambientPlayer.startCalls.size

            // Re-invoking startSession with the same exercise and cycle override must not reset state.
            harness.viewModel.startSession(exerciseId = 1L, cyclesOverride = -1)
            runCurrent()

            assertEquals(SessionPhase.EXHALE, harness.viewModel.uiState.value.breathingState.phase)
            assertEquals(1, harness.viewModel.uiState.value.breathingState.currentCycle)
            assertEquals(4_000L, harness.viewModel.uiState.value.breathingState.elapsedActiveMs)
            assertEquals(playbackStartsBefore, harness.playbackController.startCalls.size)
            assertEquals(ambientStartsBefore, harness.ambientPlayer.startCalls.size)
        } finally {
            harness.store.clear()
        }
    }

    @Test
    fun naturalCompletionKeepsCompletionCueAndPersistsRecordDespiteViewModelCleared() = runTest(testDispatcher) {
        val insertStarted = CompletableDeferred<Unit>()
        val allowInsertFinish = CompletableDeferred<Unit>()
        val harness = createHarness(
            exercise = defaultExercise(inhaleMs = 2_000L, exhaleMs = 2_000L, defaultCycles = 1),
            preferences = UserPreferences(
                cueMode = CueMode.BELL,
                natureSoundId = AudioCatalog.TRACK_SOFT_RAIN,
                startInstantly = true,
            ),
            onInsertRecord = {
                insertStarted.complete(Unit)
                allowInsertFinish.await()
            },
        )
        try {
            harness.viewModel.startSession(exerciseId = 1L)
            runCurrent()

            harness.clock.advanceBy(4_000L)
            advanceTimeBy(20L)
            runCurrent()

            assertEquals(SessionPhase.COMPLETED, harness.viewModel.uiState.value.breathingState.phase)
            assertTrue(harness.audioCuePlayer.playedCues.contains(CueType.COMPLETED))
            assertEquals(0, harness.audioCuePlayer.stopCurrentCount)
            assertTrue(harness.ambientPlayer.stopCount >= 1)
            assertTrue(harness.playbackController.stopCount >= 1)
            assertEquals(0, harness.audioFocusManager.abandonCount)
            assertTrue(insertStarted.isCompleted)

            // Simulate user navigating away while recordSession() is still suspended on disk I/O.
            harness.store.clear()
            runCurrent()
            assertTrue(harness.audioFocusManager.abandonCount >= 1)

            allowInsertFinish.complete(Unit)
            runCurrent()

            assertEquals(1, harness.sessionRecordDao.inserted.size)
            val saved = harness.sessionRecordDao.inserted.single()
            assertEquals("Equal Breathing", saved.exerciseName)
            assertEquals(SessionKind.BREATHING, saved.kind)
            assertEquals(4.0, saved.durationSeconds, 0.001)
        } finally {
            harness.store.clear()
        }
    }

    @Test
    fun naturalCompletionAbandonsAudioFocusAfterCompletionDelay() = runTest(testDispatcher) {
        val harness = createHarness(
            exercise = defaultExercise(inhaleMs = 2_000L, exhaleMs = 2_000L, defaultCycles = 1),
            preferences = UserPreferences(
                cueMode = CueMode.BELL,
                natureSoundId = null,
                startInstantly = true,
            ),
        )
        try {
            harness.viewModel.startSession(exerciseId = 1L)
            runCurrent()

            harness.clock.advanceBy(4_000L)
            advanceTimeBy(20L)
            runCurrent()

            assertEquals(SessionPhase.COMPLETED, harness.viewModel.uiState.value.breathingState.phase)
            assertEquals(0, harness.audioCuePlayer.stopCurrentCount)
            assertEquals(0, harness.audioFocusManager.abandonCount)

            advanceTimeBy(4_000L)
            runCurrent()

            assertEquals(1, harness.audioFocusManager.abandonCount)
            assertEquals(0, harness.audioCuePlayer.stopCurrentCount)
        } finally {
            harness.store.clear()
        }
    }

    @Test
    fun cancelBeforeSlowExerciseLoadNeverStartsPlaybackOrAmbient() = runTest(testDispatcher) {
        val loadGate = CompletableDeferred<ExerciseEntity?>()
        val harness = createHarness(
            preferences = UserPreferences(
                cueMode = CueMode.BELL,
                natureSoundId = AudioCatalog.TRACK_SOFT_RAIN,
                startInstantly = true,
            ),
            getByIdOverride = { loadGate.await() },
        )
        try {
            harness.viewModel.startSession(exerciseId = 1L)
            runCurrent()

            harness.viewModel.cancelAndCleanup()
            loadGate.complete(defaultExercise())
            runCurrent()

            assertFalse(harness.viewModel.uiState.value.isLoaded)
            assertTrue(harness.playbackController.startCalls.isEmpty())
            assertTrue(harness.ambientPlayer.startCalls.isEmpty())
            assertEquals(0, harness.audioFocusManager.requestCount)
        } finally {
            harness.store.clear()
        }
    }

    @Test
    fun playbackServiceIsGatedOnActiveAudioAndStopsWhenAudioDisabled() = runTest(testDispatcher) {
        val silentHarness = createHarness(
            preferences = UserPreferences(
                cueMode = CueMode.OFF,
                natureSoundId = null,
                startInstantly = true,
            ),
        )
        try {
            silentHarness.viewModel.startSession(exerciseId = 1L)
            runCurrent()

            assertFalse(silentHarness.viewModel.uiState.value.shouldRunPlaybackService)
            assertTrue(silentHarness.playbackController.startCalls.isEmpty())

            // Pause and resume during a silent session must still never start the playback service.
            silentHarness.viewModel.togglePause()
            silentHarness.viewModel.togglePause()
            runCurrent()
            assertTrue(silentHarness.playbackController.startCalls.isEmpty())

            // Enabling ambient sound during the session starts the playback service.
            silentHarness.preferencesStore.setNatureSoundId(AudioCatalog.TRACK_SOFT_RAIN)
            runCurrent()
            assertTrue(silentHarness.viewModel.uiState.value.shouldRunPlaybackService)
            assertEquals(1, silentHarness.playbackController.startCalls.size)

            // Disabling ambient sound with CueMode.OFF stops the playback service.
            val stopsBeforeDisable = silentHarness.playbackController.stopCount
            silentHarness.preferencesStore.setNatureSoundId(null)
            runCurrent()
            assertFalse(silentHarness.viewModel.uiState.value.shouldRunPlaybackService)
            assertTrue(silentHarness.playbackController.stopCount > stopsBeforeDisable)
        } finally {
            silentHarness.store.clear()
        }

        val audioHarness = createHarness(
            preferences = UserPreferences(
                cueMode = CueMode.BELL,
                natureSoundId = null,
                startInstantly = true,
            ),
        )
        try {
            audioHarness.viewModel.startSession(exerciseId = 1L)
            runCurrent()

            assertTrue(audioHarness.viewModel.uiState.value.shouldRunPlaybackService)
            assertEquals(1, audioHarness.playbackController.startCalls.size)
        } finally {
            audioHarness.store.clear()
        }
    }

    @Test
    fun highFrequencyEngineTicksUpdateProgressStateWithoutRedundantUiStateEmissions() = runTest(testDispatcher) {
        val harness = createHarness(
            exercise = defaultExercise(inhaleMs = 4_000L, exhaleMs = 4_000L, defaultCycles = 1),
            preferences = UserPreferences(
                cueMode = CueMode.OFF,
                natureSoundId = null,
                startInstantly = true,
            ),
        )
        try {
            harness.viewModel.startSession(exerciseId = 1L)
            runCurrent()

            val uiEmissions = mutableListOf<SessionScreenUiState>()
            val progressEmissions = mutableListOf<SessionProgressState>()
            val collectorDispatcher = UnconfinedTestDispatcher(testScheduler)
            val uiJob = backgroundScope.launch(collectorDispatcher) {
                harness.viewModel.uiState.collect { uiEmissions.add(it) }
            }
            val progressJob = backgroundScope.launch(collectorDispatcher) {
                harness.viewModel.progressState.collect { progressEmissions.add(it) }
            }

            // Drop the initial StateFlow replay values so we only measure tick-driven emissions.
            uiEmissions.clear()
            progressEmissions.clear()

            // Advance 25 ticks (500 ms total), staying strictly within the first second of INHALE.
            repeat(25) {
                harness.clock.advanceBy(20L)
                advanceTimeBy(20L)
                runCurrent()
            }

            assertEquals(25, progressEmissions.size)
            assertEquals(0, uiEmissions.size)
            assertEquals(500f / 4_000f, harness.viewModel.progressState.value.phaseProgress, 0.001f)

            // Advance the remaining 500 ms to cross the 1-second boundary (remainingSeconds 4 -> 3).
            repeat(25) {
                harness.clock.advanceBy(20L)
                advanceTimeBy(20L)
                runCurrent()
            }

            assertEquals(50, progressEmissions.size)
            assertEquals(1, uiEmissions.size)
            assertEquals(3, harness.viewModel.uiState.value.breathingState.remainingPhaseSeconds)
            assertEquals(1_000L, harness.viewModel.uiState.value.breathingState.elapsedActiveMs)

            uiJob.cancel()
            progressJob.cancel()
        } finally {
            harness.store.clear()
        }
    }

    private fun defaultExercise(
        id: Long = 1L,
        inhaleMs: Long = 4_000L,
        exhaleMs: Long = 4_000L,
        defaultCycles: Int = 2,
    ): ExerciseEntity = ExerciseEntity(
        id = id,
        name = "Equal Breathing",
        isDefault = true,
        isBreathHoldTest = false,
        inhaleMs = inhaleMs,
        holdAfterInhaleMs = 0L,
        exhaleMs = exhaleMs,
        holdAfterExhaleMs = 0L,
        defaultCycles = defaultCycles,
        colorArgb = 0xFF1E5B63L,
    )

    private fun createHarness(
        exercise: ExerciseEntity = defaultExercise(),
        preferences: UserPreferences = UserPreferences(),
        getByIdOverride: (suspend (Long) -> ExerciseEntity?)? = null,
        onInsertRecord: (suspend (SessionRecordEntity) -> Unit)? = null,
    ): TestHarness {
        val clock = FakeSessionClock()
        val exerciseDao = FakeExerciseDao(
            exercises = mutableMapOf(exercise.id to exercise),
            getByIdOverride = getByIdOverride,
        )
        val sessionRecordDao = FakeSessionRecordDao(onInsert = onInsertRecord)
        val preferencesStore = FakeUserPreferencesStore(preferences)
        val audioCuePlayer = FakeAudioCuePlayer()
        val ambientPlayer = FakeAmbientSoundPlayer()
        val audioFocusManager = FakeAudioFocusManager()
        val serviceBridge = BreathingServiceBridge()
        val playbackController = FakePlaybackSessionController()
        val hapticsController = FakeHapticsController()

        val store = ViewModelStore()
        val provider = ViewModelProvider.create(
            store = store,
            factory = viewModelFactory {
                initializer {
                    BreathingSessionViewModel(
                        clock = clock,
                        exerciseRepository = ExerciseRepository(exerciseDao),
                        progressRepository = ProgressRepository(sessionRecordDao),
                        preferencesStore = preferencesStore,
                        audioCuePlayer = audioCuePlayer,
                        ambientSoundPlayer = ambientPlayer,
                        audioFocusManager = audioFocusManager,
                        serviceBridge = serviceBridge,
                        playbackSessionController = playbackController,
                        hapticsController = hapticsController,
                        engineDispatcher = testDispatcher,
                    )
                }
            },
        )
        val viewModel = provider.get(BreathingSessionViewModel::class)
        return TestHarness(
            clock = clock,
            store = store,
            viewModel = viewModel,
            sessionRecordDao = sessionRecordDao,
            preferencesStore = preferencesStore,
            audioCuePlayer = audioCuePlayer,
            ambientPlayer = ambientPlayer,
            audioFocusManager = audioFocusManager,
            playbackController = playbackController,
        )
    }

    private data class TestHarness(
        val clock: FakeSessionClock,
        val store: ViewModelStore,
        val viewModel: BreathingSessionViewModel,
        val sessionRecordDao: FakeSessionRecordDao,
        val preferencesStore: FakeUserPreferencesStore,
        val audioCuePlayer: FakeAudioCuePlayer,
        val ambientPlayer: FakeAmbientSoundPlayer,
        val audioFocusManager: FakeAudioFocusManager,
        val playbackController: FakePlaybackSessionController,
    )

    private class FakeSessionClock(var nowMs: Long = 0L) : MonotonicClock {
        override fun elapsedRealtimeMs(): Long = nowMs
        fun advanceBy(deltaMs: Long) {
            nowMs += deltaMs
        }
    }

    private class FakeExerciseDao(
        private val exercises: MutableMap<Long, ExerciseEntity>,
        private val getByIdOverride: (suspend (Long) -> ExerciseEntity?)? = null,
    ) : ExerciseDao {
        private val flow = MutableStateFlow(exercises.values.toList())

        override fun observeDefaultExercises(): Flow<List<ExerciseEntity>> =
            flow.map { list -> list.filter { it.isDefault } }

        override fun observeCustomExercises(): Flow<List<ExerciseEntity>> =
            flow.map { list -> list.filter { !it.isDefault } }

        override suspend fun getAllExercisesOnce(): List<ExerciseEntity> = exercises.values.toList()

        override fun observeById(id: Long): Flow<ExerciseEntity?> =
            flow.map { list -> list.firstOrNull { it.id == id } }

        override suspend fun getById(id: Long): ExerciseEntity? =
            getByIdOverride?.invoke(id) ?: exercises[id]

        override suspend fun getMaxCustomSortOrder(): Int =
            exercises.values.filter { !it.isDefault }.maxOfOrNull { it.sortOrder } ?: -1

        override suspend fun insert(entity: ExerciseEntity): Long {
            val id = if (entity.id == 0L) (exercises.keys.maxOrNull() ?: 0L) + 1L else entity.id
            exercises[id] = entity.copy(id = id)
            flow.value = exercises.values.toList()
            return id
        }

        override suspend fun insertAll(entities: List<ExerciseEntity>): List<Long> =
            entities.map { insert(it) }

        override suspend fun update(entity: ExerciseEntity) {
            exercises[entity.id] = entity
            flow.value = exercises.values.toList()
        }

        override suspend fun updateSortOrder(id: Long, sortOrder: Int) {
            exercises[id]?.let { exercises[id] = it.copy(sortOrder = sortOrder) }
            flow.value = exercises.values.toList()
        }

        override suspend fun deleteCustomById(id: Long) {
            exercises.remove(id)
            flow.value = exercises.values.toList()
        }

        override suspend fun deleteAll() {
            exercises.clear()
            flow.value = emptyList()
        }
    }

    private class FakeSessionRecordDao(
        private val onInsert: (suspend (SessionRecordEntity) -> Unit)? = null,
    ) : SessionRecordDao {
        val inserted = mutableListOf<SessionRecordEntity>()
        private val flow = MutableStateFlow<List<SessionRecordEntity>>(emptyList())

        override fun observeAll(): Flow<List<SessionRecordEntity>> = flow

        override fun observeByKind(kind: SessionKind): Flow<List<SessionRecordEntity>> =
            flow.map { list -> list.filter { it.kind == kind } }

        override suspend fun getAllOnce(): List<SessionRecordEntity> = inserted.toList()

        override suspend fun insert(entity: SessionRecordEntity): Long {
            onInsert?.invoke(entity)
            val saved = entity.copy(id = (inserted.size + 1).toLong())
            inserted.add(saved)
            flow.value = inserted.toList()
            return saved.id
        }

        override suspend fun insertAll(entities: List<SessionRecordEntity>) {
            entities.forEach { insert(it) }
        }

        override suspend fun update(entity: SessionRecordEntity) {
            val idx = inserted.indexOfFirst { it.id == entity.id }
            if (idx >= 0) {
                inserted[idx] = entity
                flow.value = inserted.toList()
            }
        }

        override suspend fun deleteById(id: Long) {
            inserted.removeAll { it.id == id }
            flow.value = inserted.toList()
        }

        override suspend fun deleteAll() {
            inserted.clear()
            flow.value = emptyList()
        }
    }

    private class FakeUserPreferencesStore(initial: UserPreferences) : UserPreferencesStore {
        private val state = MutableStateFlow(initial)
        override val preferences: Flow<UserPreferences> = state

        override suspend fun getCurrent(): UserPreferences = state.value

        override suspend fun setThemeMode(mode: ThemeMode) {
            state.value = state.value.copy(themeMode = mode)
        }

        override suspend fun setCueMode(mode: CueMode) {
            state.value = state.value.copy(cueMode = mode)
        }

        override suspend fun setNatureSoundId(soundId: String?) {
            state.value = state.value.copy(natureSoundId = soundId)
        }

        override suspend fun setNatureSoundGain(gain: Float) {
            state.value = state.value.copy(natureSoundGain = gain)
        }

        override suspend fun setVibrationEnabled(enabled: Boolean) {
            state.value = state.value.copy(vibrationEnabled = enabled)
        }

        override suspend fun setStartInstantly(enabled: Boolean) {
            state.value = state.value.copy(startInstantly = enabled)
        }

        override suspend fun setHideCountdown(hidden: Boolean) {
            state.value = state.value.copy(hideCountdown = hidden)
        }

        override suspend fun setHideTimer(hidden: Boolean) {
            state.value = state.value.copy(hideTimer = hidden)
        }

        override suspend fun setHideCycleIndicator(hidden: Boolean) {
            state.value = state.value.copy(hideCycleIndicator = hidden)
        }

        override suspend fun replaceAll(prefs: UserPreferences) {
            state.value = prefs
        }

        override suspend fun resetToDefaults() {
            state.value = UserPreferences()
        }
    }

    private class FakeAudioCuePlayer : AudioCuePlayer {
        val playedCues = mutableListOf<CueType>()
        var stopCurrentCount = 0

        override fun prepare(mode: CueMode) = Unit

        override fun playCue(cue: CueType, mode: CueMode, muted: Boolean) {
            if (!muted && mode != CueMode.OFF) {
                playedCues.add(cue)
            }
        }

        override fun stopCurrent() {
            stopCurrentCount++
        }

        override fun release() = Unit
    }

    private class FakeAmbientSoundPlayer : AmbientSoundPlayer {
        val startCalls = mutableListOf<String?>()
        var stopCount = 0

        override fun startOrUpdate(trackId: String?, gain: Float, muted: Boolean) {
            startCalls.add(trackId)
        }

        override fun setGain(gain: Float) = Unit
        override fun setMuted(muted: Boolean) = Unit
        override fun setDucking(ducked: Boolean) = Unit
        override fun pause() = Unit
        override fun resume() = Unit

        override fun stop() {
            stopCount++
        }

        override fun release() = Unit
    }

    private class FakeAudioFocusManager : AudioFocusManager {
        var requestCount = 0
        var abandonCount = 0

        override fun requestFocus(onAction: (AudioFocusAction) -> Unit): Boolean {
            requestCount++
            return true
        }

        override fun abandonFocus() {
            abandonCount++
        }
    }

    private class FakePlaybackSessionController : PlaybackSessionController {
        val startCalls = mutableListOf<Pair<String, Boolean>>()
        var stopCount = 0

        override fun startOrUpdate(title: String, isPaused: Boolean) {
            startCalls.add(title to isPaused)
        }

        override fun stop() {
            stopCount++
        }
    }

    private class FakeHapticsController : HapticsController {
        override val hasVibrator: Boolean = true
        override fun triggerForCue(cue: CueType, enabled: Boolean) = Unit
    }
}
