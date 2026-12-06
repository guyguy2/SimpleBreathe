package com.happypuppy.simplebreathe.feature.session

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplebreathe.core.audio.AmbientSoundPlayer
import com.happypuppy.simplebreathe.core.audio.AudioCuePlayer
import com.happypuppy.simplebreathe.core.audio.AudioFocusAction
import com.happypuppy.simplebreathe.core.audio.AudioFocusManager
import com.happypuppy.simplebreathe.core.audio.BreathingPlaybackService
import com.happypuppy.simplebreathe.core.audio.BreathingServiceBridge
import com.happypuppy.simplebreathe.core.audio.CueType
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
import com.happypuppy.simplebreathe.domain.model.Exercise
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
}

class BreathingSessionViewModel(
    private val appContext: Context,
    private val clock: MonotonicClock,
    private val exerciseRepository: ExerciseRepository,
    private val progressRepository: ProgressRepository,
    private val preferencesStore: UserPreferencesStore,
    private val audioCuePlayer: AudioCuePlayer,
    private val ambientSoundPlayer: AmbientSoundPlayer,
    private val audioFocusManager: AudioFocusManager,
    private val serviceBridge: BreathingServiceBridge,
    private val hapticsController: HapticsController,
) : ViewModel() {

    private val breathingEngine = BreathingSessionEngine(clock = clock)
    private val breathHoldEngine = BreathHoldTestEngine(clock = clock)

    private val _uiState = MutableStateFlow(SessionScreenUiState())
    val uiState: StateFlow<SessionScreenUiState> = _uiState.asStateFlow()

    private var startedExerciseId: Long = -1L
    private var lastCyclesOverride: Int = -1
    private var isCleanedUp: Boolean = false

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
                }
            }
        }

        viewModelScope.launch {
            breathingEngine.state.collect { state ->
                _uiState.update { it.copy(breathingState = state) }
            }
        }

        viewModelScope.launch {
            breathHoldEngine.state.collect { state ->
                _uiState.update { it.copy(holdState = state) }
            }
        }

        viewModelScope.launch {
            breathingEngine.events.collect { event ->
                when (event) {
                    is BreathingSessionEvent.PhaseEntered -> handleBreathingPhase(event.phase)
                    is BreathingSessionEvent.SessionCompleted -> {
                        progressRepository.recordSession(
                            exerciseId = event.exerciseId,
                            exerciseName = event.title,
                            kind = SessionKind.BREATHING,
                            durationSeconds = event.durationSeconds,
                            completedAtEpochMs = event.completedAtEpochMs,
                        )
                        teardownMediaOnly()
                    }
                }
            }
        }

        viewModelScope.launch {
            breathHoldEngine.events.collect { event ->
                when (event) {
                    is BreathHoldEvent.PhaseEntered -> handleHoldPhase(event.phase)
                    is BreathHoldEvent.BreathHoldCompleted -> {
                        progressRepository.recordSession(
                            exerciseId = event.exerciseId,
                            exerciseName = event.title,
                            kind = SessionKind.BREATH_HOLD_TEST,
                            durationSeconds = event.durationSeconds,
                            completedAtEpochMs = event.completedAtEpochMs,
                        )
                        teardownMediaOnly()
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

        viewModelScope.launch {
            val exercise = exerciseRepository.getById(exerciseId) ?: return@launch
            val prefs = preferencesStore.getCurrent()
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
        isCleanedUp = false
        launchEnginesAndMedia(exercise, lastCyclesOverride, _uiState.value.preferences)
    }

    fun togglePause() {
        if (_uiState.value.isBreathHoldTest) return
        val current = _uiState.value.breathingState
        if (!current.isRunning) return

        if (current.isPaused) {
            breathingEngine.resume()
            ambientSoundPlayer.resume()
            BreathingPlaybackService.startOrUpdate(
                appContext,
                title = current.title,
                isPaused = false,
            )
        } else {
            breathingEngine.pause()
            audioCuePlayer.stopCurrent()
            ambientSoundPlayer.pause()
            BreathingPlaybackService.startOrUpdate(
                appContext,
                title = current.title,
                isPaused = true,
            )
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
        if (isCleanedUp) return
        isCleanedUp = true
        breathingEngine.cancel()
        breathHoldEngine.cancel()
        teardownMediaOnly()
    }

    override fun onCleared() {
        cancelAndCleanup()
        super.onCleared()
    }

    private fun launchEnginesAndMedia(
        exercise: Exercise,
        cyclesOverride: Int,
        prefs: UserPreferences,
    ) {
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

        BreathingPlaybackService.startOrUpdate(
            context = appContext,
            title = exercise.name,
            isPaused = false,
        )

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
        _uiState.value.holdState.isRunning
    } else {
        _uiState.value.breathingState.isRunning && !_uiState.value.breathingState.isPaused
    }

    private fun teardownMediaOnly() {
        ambientSoundPlayer.stop()
        audioFocusManager.abandonFocus()
        serviceBridge.clearCallbacks()
        BreathingPlaybackService.stop(appContext)
    }
}

internal fun SessionPhase.toCueType(): CueType? = when (this) {
    SessionPhase.RELAX -> CueType.RELAX
    SessionPhase.FOCUS -> CueType.FOCUS
    SessionPhase.INHALE -> CueType.INHALE
    SessionPhase.HOLD_IN, SessionPhase.HOLD_OUT -> CueType.HOLD
    SessionPhase.EXHALE -> CueType.EXHALE
    SessionPhase.COMPLETED -> CueType.COMPLETED
    SessionPhase.IDLE -> null
}

internal fun BreathHoldPhase.toCueType(): CueType? = when (this) {
    BreathHoldPhase.RELAX -> CueType.RELAX
    BreathHoldPhase.PREP_INHALE -> CueType.INHALE
    BreathHoldPhase.PREP_EXHALE -> CueType.EXHALE
    BreathHoldPhase.DEEP_BREATH -> CueType.DEEP_BREATH
    BreathHoldPhase.HOLDING -> CueType.HOLD
    BreathHoldPhase.COMPLETED -> CueType.COMPLETED
    BreathHoldPhase.IDLE -> null
}
