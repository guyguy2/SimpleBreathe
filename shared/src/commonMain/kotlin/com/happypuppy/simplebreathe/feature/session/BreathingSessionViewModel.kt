package com.happypuppy.simplebreathe.feature.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesStore
import com.happypuppy.simplebreathe.data.repository.ExerciseRepository
import com.happypuppy.simplebreathe.data.repository.ProgressRepository
import com.happypuppy.simplebreathe.domain.engine.BreathHoldEvent
import com.happypuppy.simplebreathe.domain.engine.BreathHoldPhase
import com.happypuppy.simplebreathe.domain.engine.BreathHoldPlan
import com.happypuppy.simplebreathe.domain.engine.BreathHoldState
import com.happypuppy.simplebreathe.domain.engine.BreathHoldTestEngine
import com.happypuppy.simplebreathe.domain.engine.BreathingSessionEngine
import com.happypuppy.simplebreathe.domain.engine.BreathingSessionEvent
import com.happypuppy.simplebreathe.domain.engine.BreathingSessionState
import com.happypuppy.simplebreathe.domain.engine.BreathingStepPlan
import com.happypuppy.simplebreathe.domain.engine.SessionPhase
import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.Exercise
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SessionProgressState(
    val phaseProgress: Float = 0f,
    val overallProgress: Float = 0f,
)

data class SessionScreenUiState(
    val isLoaded: Boolean = false,
    val isBreathHoldTest: Boolean = false,
    val exercise: Exercise? = null,
    val breathingState: BreathingSessionState = BreathingSessionState(),
    val holdState: BreathHoldState = BreathHoldState(),
    val preferences: UserPreferences = UserPreferences(),
    val isMuted: Boolean = false,
    val isEndedByExternalStop: Boolean = false,
) {
    val isActiveForWakeLock: Boolean
        get() = if (isBreathHoldTest) {
            holdState.isRunning
        } else {
            breathingState.isRunning && !breathingState.isPaused
        }

    val shouldRunPlaybackService: Boolean
        get() {
            val isSessionRunning = if (isBreathHoldTest) holdState.isRunning else breathingState.isRunning
            return isLoaded && isSessionRunning &&
                (preferences.cueMode != CueMode.OFF || AudioCatalog.findAmbientTrack(preferences.natureSoundId) != null)
        }
}

class BreathingSessionViewModel(
    private val clock: MonotonicClock,
    private val exerciseRepository: ExerciseRepository,
    private val progressRepository: ProgressRepository,
    private val preferencesStore: UserPreferencesStore,
    private val audioCuePlayer: AudioCuePlayer,
    private val ambientSoundPlayer: AmbientSoundPlayer,
    private val audioFocusManager: AudioFocusManager,
    private val serviceBridge: BreathingServiceBridge,
    private val playbackSessionController: PlaybackSessionController,
    private val hapticsController: HapticsController,
    private val engineDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : ViewModel() {

    private val breathingEngine = BreathingSessionEngine(
        clock = clock,
        dispatcher = engineDispatcher,
    )
    private val breathHoldEngine = BreathHoldTestEngine(
        clock = clock,
        dispatcher = engineDispatcher,
    )

    private val _uiState = MutableStateFlow(SessionScreenUiState())
    val uiState: StateFlow<SessionScreenUiState> = _uiState.asStateFlow()

    private val _progressState = MutableStateFlow(SessionProgressState())
    val progressState: StateFlow<SessionProgressState> = _progressState.asStateFlow()

    private var startedExerciseId: Long = -1L
    private var lastCyclesOverride: Int = -1
    private var isCleanedUp: Boolean = false
    private var startJob: Job? = null
    private var delayedFocusAbandonJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesStore.preferences.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
                if (_uiState.value.isLoaded && isSessionCurrentlyActive()) {
                    audioCuePlayer.prepare(prefs.cueMode)
                    ambientSoundPlayer.startOrUpdate(
                        trackId = prefs.natureSoundId,
                        gain = prefs.natureSoundGain,
                        muted = _uiState.value.isMuted,
                    )
                    if (hasActiveAudio(prefs)) {
                        playbackSessionController.startOrUpdate(
                            title = _uiState.value.exercise?.name.orEmpty(),
                            isPaused = _uiState.value.breathingState.isPaused,
                        )
                    } else {
                        playbackSessionController.stop()
                    }
                }
            }
        }

        viewModelScope.launch {
            breathingEngine.state.collect { state ->
                _progressState.value = SessionProgressState(
                    phaseProgress = state.phaseProgress,
                    overallProgress = if (state.totalPlannedMs > 0L) {
                        (state.elapsedActiveMs.toFloat() / state.totalPlannedMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    },
                )
                val quantized = state.copy(
                    phaseProgress = 0f,
                    elapsedActiveMs = if (state.phase == SessionPhase.COMPLETED) {
                        state.totalPlannedMs
                    } else {
                        (state.elapsedActiveMs / 1_000L) * 1_000L
                    },
                )
                _uiState.update { it.copy(breathingState = quantized) }
            }
        }

        viewModelScope.launch {
            breathHoldEngine.state.collect { state ->
                _progressState.value = SessionProgressState(
                    phaseProgress = state.phaseProgress,
                    overallProgress = state.phaseProgress,
                )
                val quantized = state.copy(
                    phaseProgress = 0f,
                    holdElapsedMs = if (state.phase == BreathHoldPhase.COMPLETED) {
                        state.holdElapsedMs
                    } else {
                        (state.holdElapsedMs / 100L) * 100L
                    },
                )
                _uiState.update { it.copy(holdState = quantized) }
            }
        }

        viewModelScope.launch {
            breathingEngine.events.collect { event ->
                when (event) {
                    is BreathingSessionEvent.PhaseEntered -> handleBreathingPhase(event.phase)
                    is BreathingSessionEvent.SessionCompleted -> {
                        teardownMediaOnly(stopCue = false)
                        withContext(NonCancellable) {
                            progressRepository.recordSession(
                                exerciseId = event.exerciseId,
                                exerciseName = event.title,
                                kind = SessionKind.BREATHING,
                                durationSeconds = event.durationSeconds,
                                completedAtEpochMs = event.completedAtEpochMs,
                            )
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            breathHoldEngine.events.collect { event ->
                when (event) {
                    is BreathHoldEvent.PhaseEntered -> handleHoldPhase(event.phase)
                    is BreathHoldEvent.BreathHoldCompleted -> {
                        teardownMediaOnly(stopCue = false)
                        withContext(NonCancellable) {
                            progressRepository.recordSession(
                                exerciseId = event.exerciseId,
                                exerciseName = event.title,
                                kind = SessionKind.BREATH_HOLD_TEST,
                                durationSeconds = event.durationSeconds,
                                completedAtEpochMs = event.completedAtEpochMs,
                            )
                        }
                    }
                }
            }
        }
    }

    fun startSession(exerciseId: Long, cyclesOverride: Int = -1) {
        if (startedExerciseId == exerciseId && lastCyclesOverride == cyclesOverride) return
        startedExerciseId = exerciseId
        lastCyclesOverride = cyclesOverride
        isCleanedUp = false

        startJob?.cancel()
        startJob = viewModelScope.launch {
            val exercise = exerciseRepository.getById(exerciseId) ?: return@launch
            val prefs = preferencesStore.getCurrent()
            if (isCleanedUp || !isActive) return@launch
            _uiState.update {
                it.copy(
                    isLoaded = true,
                    isBreathHoldTest = exercise.isBreathHoldTest,
                    exercise = exercise,
                    preferences = prefs,
                    isEndedByExternalStop = false,
                )
            }
            launchEnginesAndMedia(exercise, cyclesOverride, prefs)
        }
    }

    fun repeatSession() {
        val exercise = _uiState.value.exercise ?: return
        startJob?.cancel()
        startJob = null
        delayedFocusAbandonJob?.cancel()
        delayedFocusAbandonJob = null
        isCleanedUp = false
        launchEnginesAndMedia(exercise, lastCyclesOverride, _uiState.value.preferences)
    }

    fun togglePause() {
        if (_uiState.value.isBreathHoldTest) return
        val current = breathingEngine.state.value
        if (!current.isRunning) return

        val hasAudio = hasActiveAudio(_uiState.value.preferences)
        if (current.isPaused) {
            breathingEngine.resume()
            ambientSoundPlayer.resume()
            if (hasAudio) {
                playbackSessionController.startOrUpdate(
                    title = current.title,
                    isPaused = false,
                )
            }
        } else {
            breathingEngine.pause()
            audioCuePlayer.stopCurrent()
            ambientSoundPlayer.pause()
            if (hasAudio) {
                playbackSessionController.startOrUpdate(
                    title = current.title,
                    isPaused = true,
                )
            }
        }
    }

    fun stopAndSaveBreathHold() {
        if (!_uiState.value.isBreathHoldTest) return
        breathHoldEngine.stopAndSave()
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = nextMuted) }
        if (nextMuted) {
            audioCuePlayer.stopCurrent()
        }
        ambientSoundPlayer.setMuted(nextMuted)
    }

    fun selectAmbientTrack(trackId: String?) {
        viewModelScope.launch {
            preferencesStore.setNatureSoundId(trackId)
        }
    }

    fun setAmbientVolume(volume: Float) {
        ambientSoundPlayer.setGain(volume)
        viewModelScope.launch {
            preferencesStore.setNatureSoundGain(volume)
        }
    }

    fun cancelAndCleanup() {
        startJob?.cancel()
        startJob = null
        if (isCleanedUp) return
        isCleanedUp = true
        breathingEngine.cancel()
        breathHoldEngine.cancel()
        teardownMediaOnly(stopCue = true)
    }

    override fun onCleared() {
        startJob?.cancel()
        startJob = null
        breathingEngine.cancel()
        breathHoldEngine.cancel()
        teardownMediaOnly(stopCue = true)
        super.onCleared()
    }

    private fun launchEnginesAndMedia(
        exercise: Exercise,
        cyclesOverride: Int,
        prefs: UserPreferences,
    ) {
        delayedFocusAbandonJob?.cancel()
        delayedFocusAbandonJob = null
        audioCuePlayer.prepare(prefs.cueMode)
        audioFocusManager.requestFocus { action ->
            when (action) {
                AudioFocusAction.PAUSE_SESSION -> {
                    if (!_uiState.value.isBreathHoldTest && !_uiState.value.breathingState.isPaused) {
                        togglePause()
                    } else {
                        ambientSoundPlayer.pause()
                    }
                }
                AudioFocusAction.DUCK_AMBIENT -> ambientSoundPlayer.setDucking(true)
                AudioFocusAction.RESTORE_VOLUME -> {
                    ambientSoundPlayer.setDucking(false)
                    if (isSessionCurrentlyActive()) {
                        ambientSoundPlayer.resume()
                    }
                }
                AudioFocusAction.NONE -> Unit
            }
        }

        serviceBridge.onTogglePause = { togglePause() }
        serviceBridge.onStopSession = {
            cancelAndCleanup()
            _uiState.update { it.copy(isEndedByExternalStop = true) }
        }

        if (hasActiveAudio(prefs)) {
            playbackSessionController.startOrUpdate(
                title = exercise.name,
                isPaused = false,
            )
        } else {
            playbackSessionController.stop()
        }

        ambientSoundPlayer.startOrUpdate(
            trackId = prefs.natureSoundId,
            gain = prefs.natureSoundGain,
            muted = _uiState.value.isMuted,
        )

        if (exercise.isBreathHoldTest) {
            breathHoldEngine.start(
                scope = viewModelScope,
                plan = BreathHoldPlan(
                    exerciseId = exercise.id,
                    title = exercise.name,
                    colorArgb = exercise.colorArgb,
                    prepCycles = exercise.prepCycles,
                    prepInhaleMs = exercise.prepInhaleMs,
                    prepExhaleMs = exercise.prepExhaleMs,
                ),
                startInstantly = prefs.startInstantly,
            )
        } else {
            val effectiveCycles = if (cyclesOverride > 0) cyclesOverride else exercise.defaultCycles
            breathingEngine.start(
                scope = viewModelScope,
                plan = BreathingStepPlan(
                    exerciseId = exercise.id,
                    title = exercise.name,
                    colorArgb = exercise.colorArgb,
                    inhaleMs = exercise.inhaleMs,
                    holdAfterInhaleMs = exercise.holdAfterInhaleMs,
                    exhaleMs = exercise.exhaleMs,
                    holdAfterExhaleMs = exercise.holdAfterExhaleMs,
                    cycles = effectiveCycles,
                ),
                startInstantly = prefs.startInstantly,
            )
        }
    }

    private fun handleBreathingPhase(phase: SessionPhase) {
        val cue = phase.toCueType() ?: return
        val state = _uiState.value
        audioCuePlayer.playCue(cue, state.preferences.cueMode, state.isMuted)
        hapticsController.triggerForCue(cue, state.preferences.vibrationEnabled)
    }

    private fun handleHoldPhase(phase: BreathHoldPhase) {
        val cue = phase.toCueType() ?: return
        val state = _uiState.value
        audioCuePlayer.playCue(cue, state.preferences.cueMode, state.isMuted)
        hapticsController.triggerForCue(cue, state.preferences.vibrationEnabled)
    }

    private fun isSessionCurrentlyActive(): Boolean = if (_uiState.value.isBreathHoldTest) {
        breathHoldEngine.state.value.isRunning
    } else {
        val current = breathingEngine.state.value
        current.isRunning && !current.isPaused
    }

    private fun hasActiveAudio(prefs: UserPreferences): Boolean =
        prefs.cueMode != CueMode.OFF || AudioCatalog.findAmbientTrack(prefs.natureSoundId) != null

    private fun teardownMediaOnly(stopCue: Boolean = true) {
        delayedFocusAbandonJob?.cancel()
        delayedFocusAbandonJob = null
        ambientSoundPlayer.stop()
        serviceBridge.clearCallbacks()
        playbackSessionController.stop()
        if (stopCue) {
            audioCuePlayer.stopCurrent()
            audioFocusManager.abandonFocus()
        } else {
            delayedFocusAbandonJob = viewModelScope.launch {
                delay(COMPLETION_FOCUS_ABANDON_DELAY_MS)
                audioFocusManager.abandonFocus()
            }
        }
    }

    companion object {
        private const val COMPLETION_FOCUS_ABANDON_DELAY_MS = 4_000L
    }
}

fun SessionPhase.toCueType(): CueType? = when (this) {
    SessionPhase.RELAX -> CueType.RELAX
    SessionPhase.FOCUS -> CueType.FOCUS
    SessionPhase.INHALE -> CueType.INHALE
    SessionPhase.HOLD_IN, SessionPhase.HOLD_OUT -> CueType.HOLD
    SessionPhase.EXHALE -> CueType.EXHALE
    SessionPhase.COMPLETED -> CueType.COMPLETED
    SessionPhase.IDLE -> null
}

fun BreathHoldPhase.toCueType(): CueType? = when (this) {
    BreathHoldPhase.RELAX -> CueType.RELAX
    BreathHoldPhase.PREP_INHALE -> CueType.INHALE
    BreathHoldPhase.PREP_EXHALE -> CueType.EXHALE
    BreathHoldPhase.DEEP_BREATH -> CueType.DEEP_BREATH
    BreathHoldPhase.HOLDING -> CueType.HOLD
    BreathHoldPhase.COMPLETED -> CueType.COMPLETED
    BreathHoldPhase.IDLE -> null
}
