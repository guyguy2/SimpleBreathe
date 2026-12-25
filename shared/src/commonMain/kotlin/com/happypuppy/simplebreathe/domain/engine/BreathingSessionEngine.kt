package com.happypuppy.simplebreathe.domain.engine

import com.happypuppy.simplebreathe.core.time.MonotonicClock
import com.happypuppy.simplebreathe.core.time.currentEpochMs
import kotlin.math.ceil
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class BreathingStepPlan(
    val exerciseId: Long,
    val title: String,
    val colorArgb: Long,
    val inhaleMs: Long,
    val holdAfterInhaleMs: Long = 0L,
    val exhaleMs: Long,
    val holdAfterExhaleMs: Long = 0L,
    val cycles: Int,
) {
    val cycleDurationMs: Long
        get() = inhaleMs + holdAfterInhaleMs + exhaleMs + holdAfterExhaleMs

    val totalPlannedMs: Long
        get() = cycleDurationMs * cycles
}

enum class SessionPhase {
    IDLE,
    RELAX,
    FOCUS,
    INHALE,
    HOLD_IN,
    EXHALE,
    HOLD_OUT,
    COMPLETED,
}

data class BreathingSessionState(
    val phase: SessionPhase = SessionPhase.IDLE,
    val title: String = "",
    val colorArgb: Long = 0L,
    val currentCycle: Int = 0,
    val totalCycles: Int = 0,
    val phaseProgress: Float = 0f,
    val phaseDurationMs: Long = 0L,
    val remainingPhaseSeconds: Int = 0,
    val elapsedActiveMs: Long = 0L,
    val totalPlannedMs: Long = 0L,
    val isPaused: Boolean = false,
    val isRunning: Boolean = false,
)

sealed interface BreathingSessionEvent {
    data class PhaseEntered(val phase: SessionPhase) : BreathingSessionEvent
    data class SessionCompleted(
        val exerciseId: Long,
        val title: String,
        val durationSeconds: Double,
        val completedAtEpochMs: Long,
    ) : BreathingSessionEvent
}

class BreathingSessionEngine(
    private val clock: MonotonicClock,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val nowEpochMs: () -> Long = { currentEpochMs() },
    private val tickIntervalMs: Long = 20L,
) {
    private val _state = MutableStateFlow(BreathingSessionState())
    val state: StateFlow<BreathingSessionState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<BreathingSessionEvent>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<BreathingSessionEvent> = _events.asSharedFlow()

    private var tickerJob: Job? = null
    private var activePlan: BreathingStepPlan? = null
    private var relaxMs: Long = DEFAULT_RELAX_MS
    private var focusMs: Long = DEFAULT_FOCUS_MS

    private var currentPhase: SessionPhase = SessionPhase.IDLE
    private var currentCycle: Int = 0
    private var phaseStartElapsedMs: Long = 0L
    private var phaseDurationMs: Long = 0L
    private var pausedInPhaseMs: Long = 0L
    private var pauseStartedElapsedMs: Long = 0L
    private var isPaused: Boolean = false
    private var completedActiveMs: Long = 0L

    fun start(
        scope: CoroutineScope,
        plan: BreathingStepPlan,
        startInstantly: Boolean = false,
        relaxDurationMs: Long = DEFAULT_RELAX_MS,
        focusDurationMs: Long = DEFAULT_FOCUS_MS,
    ) {
        require(plan.inhaleMs > 0L) { "inhaleMs must be > 0" }
        require(plan.exhaleMs > 0L) { "exhaleMs must be > 0" }
        require(plan.holdAfterInhaleMs >= 0L) { "holdAfterInhaleMs must be >= 0" }
        require(plan.holdAfterExhaleMs >= 0L) { "holdAfterExhaleMs must be >= 0" }
        require(plan.cycles >= 1) { "cycles must be >= 1" }

        tickerJob?.cancel()
        activePlan = plan
        relaxMs = relaxDurationMs.coerceAtLeast(1L)
        focusMs = focusDurationMs.coerceAtLeast(1L)
        isPaused = false
        pausedInPhaseMs = 0L
        pauseStartedElapsedMs = 0L
        completedActiveMs = 0L

        val now = clock.elapsedRealtimeMs()
        if (startInstantly) {
            currentPhase = SessionPhase.INHALE
            currentCycle = 1
            phaseDurationMs = plan.inhaleMs
        } else {
            currentPhase = SessionPhase.RELAX
            currentCycle = 0
            phaseDurationMs = relaxMs
        }
        phaseStartElapsedMs = now

        publishState(elapsedInPhaseMs = 0L)
        _events.tryEmit(BreathingSessionEvent.PhaseEntered(currentPhase))

        tickerJob = scope.launch(dispatcher) {
            while (isActive && currentPhase != SessionPhase.IDLE && currentPhase != SessionPhase.COMPLETED) {
                delay(tickIntervalMs)
                tick()
            }
        }
    }

    fun tick() {
        val plan = activePlan ?: return
        if (isPaused || currentPhase == SessionPhase.IDLE || currentPhase == SessionPhase.COMPLETED) {
            return
        }

        val now = clock.elapsedRealtimeMs()
        var elapsedInPhase = ((now - phaseStartElapsedMs) - pausedInPhaseMs).coerceAtLeast(0L)
        var settledPhase: SessionPhase? = null

        while (elapsedInPhase >= phaseDurationMs && currentPhase != SessionPhase.COMPLETED) {
            val overshoot = elapsedInPhase - phaseDurationMs
            if (isActiveBreathingPhase(currentPhase)) {
                completedActiveMs += phaseDurationMs
            }

            val next = nextTransition(plan)
            currentPhase = next.phase
            currentCycle = next.cycle
            phaseDurationMs = next.durationMs
            phaseStartElapsedMs = now - overshoot
            pausedInPhaseMs = 0L
            settledPhase = currentPhase

            if (currentPhase == SessionPhase.COMPLETED) {
                tickerJob?.cancel()
                tickerJob = null
                _state.value = BreathingSessionState(
                    phase = SessionPhase.COMPLETED,
                    title = plan.title,
                    colorArgb = plan.colorArgb,
                    currentCycle = plan.cycles,
                    totalCycles = plan.cycles,
                    phaseProgress = 1f,
                    phaseDurationMs = 0L,
                    remainingPhaseSeconds = 0,
                    elapsedActiveMs = plan.totalPlannedMs,
                    totalPlannedMs = plan.totalPlannedMs,
                    isPaused = false,
                    isRunning = false,
                )
                _events.tryEmit(BreathingSessionEvent.PhaseEntered(SessionPhase.COMPLETED))
                _events.tryEmit(
                    BreathingSessionEvent.SessionCompleted(
                        exerciseId = plan.exerciseId,
                        title = plan.title,
                        durationSeconds = plan.totalPlannedMs / 1000.0,
                        completedAtEpochMs = nowEpochMs(),
                    ),
                )
                return
            }

            elapsedInPhase = overshoot
        }

        publishState(elapsedInPhaseMs = elapsedInPhase)
        settledPhase?.let { _events.tryEmit(BreathingSessionEvent.PhaseEntered(it)) }
    }

    fun pause() {
        if (isPaused || currentPhase == SessionPhase.IDLE || currentPhase == SessionPhase.COMPLETED) {
            return
        }
        tick()
        if (currentPhase == SessionPhase.COMPLETED) return
        isPaused = true
        pauseStartedElapsedMs = clock.elapsedRealtimeMs()
        _state.value = _state.value.copy(isPaused = true)
    }

    fun resume() {
        if (!isPaused || currentPhase == SessionPhase.IDLE || currentPhase == SessionPhase.COMPLETED) {
            return
        }
        val pausedDelta = (clock.elapsedRealtimeMs() - pauseStartedElapsedMs).coerceAtLeast(0L)
        pausedInPhaseMs += pausedDelta
        isPaused = false
        tick()
    }

    fun cancel() {
        tickerJob?.cancel()
        tickerJob = null
        activePlan = null
        currentPhase = SessionPhase.IDLE
        currentCycle = 0
        isPaused = false
        pausedInPhaseMs = 0L
        completedActiveMs = 0L
        _state.value = BreathingSessionState()
    }

    private fun publishState(elapsedInPhaseMs: Long) {
        val plan = activePlan ?: return
        val clampedElapsed = elapsedInPhaseMs.coerceIn(0L, phaseDurationMs)
        val progress = if (phaseDurationMs > 0L) {
            (clampedElapsed.toFloat() / phaseDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }
        val remainingMs = (phaseDurationMs - clampedElapsed).coerceAtLeast(0L)
        val remainingSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(0)
        val activeElapsed = completedActiveMs + if (isActiveBreathingPhase(currentPhase)) clampedElapsed else 0L

        _state.value = BreathingSessionState(
            phase = currentPhase,
            title = plan.title,
            colorArgb = plan.colorArgb,
            currentCycle = currentCycle,
            totalCycles = plan.cycles,
            phaseProgress = progress,
            phaseDurationMs = phaseDurationMs,
            remainingPhaseSeconds = remainingSec,
            elapsedActiveMs = activeElapsed.coerceAtMost(plan.totalPlannedMs),
            totalPlannedMs = plan.totalPlannedMs,
            isPaused = isPaused,
            isRunning = currentPhase != SessionPhase.IDLE && currentPhase != SessionPhase.COMPLETED,
        )
    }

    private data class Transition(
        val phase: SessionPhase,
        val cycle: Int,
        val durationMs: Long,
    )

    private fun nextTransition(plan: BreathingStepPlan): Transition = when (currentPhase) {
        SessionPhase.RELAX -> Transition(SessionPhase.FOCUS, 0, focusMs)
        SessionPhase.FOCUS -> Transition(SessionPhase.INHALE, 1, plan.inhaleMs)
        SessionPhase.INHALE -> if (plan.holdAfterInhaleMs > 0L) {
            Transition(SessionPhase.HOLD_IN, currentCycle, plan.holdAfterInhaleMs)
        } else {
            Transition(SessionPhase.EXHALE, currentCycle, plan.exhaleMs)
        }
        SessionPhase.HOLD_IN -> Transition(SessionPhase.EXHALE, currentCycle, plan.exhaleMs)
        SessionPhase.EXHALE -> if (plan.holdAfterExhaleMs > 0L) {
            Transition(SessionPhase.HOLD_OUT, currentCycle, plan.holdAfterExhaleMs)
        } else {
            completeCycleOrSession(plan)
        }
        SessionPhase.HOLD_OUT -> completeCycleOrSession(plan)
        SessionPhase.IDLE, SessionPhase.COMPLETED -> Transition(SessionPhase.COMPLETED, plan.cycles, 0L)
    }

    private fun completeCycleOrSession(plan: BreathingStepPlan): Transition =
        if (currentCycle < plan.cycles) {
            Transition(SessionPhase.INHALE, currentCycle + 1, plan.inhaleMs)
        } else {
            Transition(SessionPhase.COMPLETED, plan.cycles, 0L)
        }

    private fun isActiveBreathingPhase(phase: SessionPhase): Boolean = when (phase) {
        SessionPhase.INHALE,
        SessionPhase.HOLD_IN,
        SessionPhase.EXHALE,
        SessionPhase.HOLD_OUT,
        -> true
        else -> false
    }

    companion object {
        const val DEFAULT_RELAX_MS = 3_000L
        const val DEFAULT_FOCUS_MS = 3_000L
    }
}
