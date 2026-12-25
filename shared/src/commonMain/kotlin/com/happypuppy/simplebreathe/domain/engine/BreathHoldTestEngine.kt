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

data class BreathHoldPlan(
    val exerciseId: Long,
    val title: String,
    val colorArgb: Long,
    val prepCycles: Int = 2,
    val prepInhaleMs: Long = 4_000L,
    val prepExhaleMs: Long = 4_000L,
    val relaxDurationMs: Long = 3_000L,
    val deepBreathDurationMs: Long = 3_000L,
)

enum class BreathHoldPhase {
    IDLE,
    RELAX,
    PREP_INHALE,
    PREP_EXHALE,
    DEEP_BREATH,
    HOLDING,
    COMPLETED,
}

data class BreathHoldState(
    val phase: BreathHoldPhase = BreathHoldPhase.IDLE,
    val title: String = "",
    val colorArgb: Long = 0L,
    val currentPrepCycle: Int = 0,
    val totalPrepCycles: Int = 0,
    val phaseProgress: Float = 0f,
    val remainingPhaseSeconds: Int = 0,
    val holdElapsedMs: Long = 0L,
    val isRunning: Boolean = false,
)

sealed interface BreathHoldEvent {
    data class PhaseEntered(val phase: BreathHoldPhase) : BreathHoldEvent
    data class BreathHoldCompleted(
        val exerciseId: Long,
        val title: String,
        val durationSeconds: Double,
        val completedAtEpochMs: Long,
    ) : BreathHoldEvent
}

class BreathHoldTestEngine(
    private val clock: MonotonicClock,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val nowEpochMs: () -> Long = { currentEpochMs() },
    private val tickIntervalMs: Long = 20L,
) {
    private val _state = MutableStateFlow(BreathHoldState())
    val state: StateFlow<BreathHoldState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<BreathHoldEvent>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<BreathHoldEvent> = _events.asSharedFlow()

    private var tickerJob: Job? = null
    private var activePlan: BreathHoldPlan? = null
    private var currentPhase: BreathHoldPhase = BreathHoldPhase.IDLE
    private var currentPrepCycle: Int = 0
    private var phaseStartElapsedMs: Long = 0L
    private var phaseDurationMs: Long = 0L

    fun start(
        scope: CoroutineScope,
        plan: BreathHoldPlan,
        startInstantly: Boolean = false,
    ) {
        require(plan.prepCycles >= 0) { "prepCycles must be >= 0" }
        require(plan.prepInhaleMs > 0L) { "prepInhaleMs must be > 0" }
        require(plan.prepExhaleMs > 0L) { "prepExhaleMs must be > 0" }

        tickerJob?.cancel()
        activePlan = plan
        val now = clock.elapsedRealtimeMs()
        phaseStartElapsedMs = now

        when {
            !startInstantly -> {
                currentPhase = BreathHoldPhase.RELAX
                currentPrepCycle = 0
                phaseDurationMs = plan.relaxDurationMs.coerceAtLeast(1L)
            }
            plan.prepCycles > 0 -> {
                currentPhase = BreathHoldPhase.PREP_INHALE
                currentPrepCycle = 1
                phaseDurationMs = plan.prepInhaleMs
            }
            else -> {
                currentPhase = BreathHoldPhase.DEEP_BREATH
                currentPrepCycle = 0
                phaseDurationMs = plan.deepBreathDurationMs.coerceAtLeast(1L)
            }
        }

        publishState(elapsedInPhaseMs = 0L)
        _events.tryEmit(BreathHoldEvent.PhaseEntered(currentPhase))

        tickerJob = scope.launch(dispatcher) {
            while (isActive && currentPhase != BreathHoldPhase.IDLE && currentPhase != BreathHoldPhase.COMPLETED) {
                delay(tickIntervalMs)
                tick()
            }
        }
    }

    fun tick() {
        val plan = activePlan ?: return
        if (currentPhase == BreathHoldPhase.IDLE || currentPhase == BreathHoldPhase.COMPLETED) {
            return
        }

        val now = clock.elapsedRealtimeMs()
        var elapsedInPhase = (now - phaseStartElapsedMs).coerceAtLeast(0L)

        if (currentPhase == BreathHoldPhase.HOLDING) {
            publishState(elapsedInPhaseMs = elapsedInPhase)
            return
        }

        var settledPhase: BreathHoldPhase? = null
        while (currentPhase != BreathHoldPhase.HOLDING && elapsedInPhase >= phaseDurationMs) {
            val overshoot = elapsedInPhase - phaseDurationMs
            val next = nextPrepTransition(plan)
            currentPhase = next.phase
            currentPrepCycle = next.prepCycle
            phaseDurationMs = next.durationMs
            phaseStartElapsedMs = now - overshoot
            settledPhase = currentPhase
            elapsedInPhase = overshoot
        }

        publishState(elapsedInPhaseMs = elapsedInPhase)
        settledPhase?.let { _events.tryEmit(BreathHoldEvent.PhaseEntered(it)) }
    }

    fun stopAndSave(): Boolean {
        val plan = activePlan ?: return false
        if (currentPhase != BreathHoldPhase.HOLDING) return false

        val finalHoldMs = (clock.elapsedRealtimeMs() - phaseStartElapsedMs).coerceAtLeast(100L)
        tickerJob?.cancel()
        tickerJob = null
        currentPhase = BreathHoldPhase.COMPLETED

        _state.value = BreathHoldState(
            phase = BreathHoldPhase.COMPLETED,
            title = plan.title,
            colorArgb = plan.colorArgb,
            currentPrepCycle = plan.prepCycles,
            totalPrepCycles = plan.prepCycles,
            phaseProgress = 1f,
            remainingPhaseSeconds = 0,
            holdElapsedMs = finalHoldMs,
            isRunning = false,
        )
        _events.tryEmit(BreathHoldEvent.PhaseEntered(BreathHoldPhase.COMPLETED))
        _events.tryEmit(
            BreathHoldEvent.BreathHoldCompleted(
                exerciseId = plan.exerciseId,
                title = plan.title,
                durationSeconds = finalHoldMs / 1000.0,
                completedAtEpochMs = nowEpochMs(),
            ),
        )
        return true
    }

    fun cancel() {
        tickerJob?.cancel()
        tickerJob = null
        activePlan = null
        currentPhase = BreathHoldPhase.IDLE
        currentPrepCycle = 0
        _state.value = BreathHoldState()
    }

    private fun publishState(elapsedInPhaseMs: Long) {
        val plan = activePlan ?: return
        if (currentPhase == BreathHoldPhase.HOLDING) {
            _state.value = BreathHoldState(
                phase = BreathHoldPhase.HOLDING,
                title = plan.title,
                colorArgb = plan.colorArgb,
                currentPrepCycle = plan.prepCycles,
                totalPrepCycles = plan.prepCycles,
                phaseProgress = 1f,
                remainingPhaseSeconds = 0,
                holdElapsedMs = elapsedInPhaseMs,
                isRunning = true,
            )
            return
        }

        val clamped = elapsedInPhaseMs.coerceIn(0L, phaseDurationMs)
        val progress = if (phaseDurationMs > 0L) {
            (clamped.toFloat() / phaseDurationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }
        val remainingSec = ceil((phaseDurationMs - clamped).coerceAtLeast(0L) / 1000.0)
            .toInt()
            .coerceAtLeast(0)

        _state.value = BreathHoldState(
            phase = currentPhase,
            title = plan.title,
            colorArgb = plan.colorArgb,
            currentPrepCycle = currentPrepCycle,
            totalPrepCycles = plan.prepCycles,
            phaseProgress = progress,
            remainingPhaseSeconds = remainingSec,
            holdElapsedMs = 0L,
            isRunning = true,
        )
    }

    private data class PrepTransition(
        val phase: BreathHoldPhase,
        val prepCycle: Int,
        val durationMs: Long,
    )

    private fun nextPrepTransition(plan: BreathHoldPlan): PrepTransition = when (currentPhase) {
        BreathHoldPhase.RELAX -> if (plan.prepCycles > 0) {
            PrepTransition(BreathHoldPhase.PREP_INHALE, 1, plan.prepInhaleMs)
        } else {
            PrepTransition(BreathHoldPhase.DEEP_BREATH, 0, plan.deepBreathDurationMs.coerceAtLeast(1L))
        }
        BreathHoldPhase.PREP_INHALE -> PrepTransition(BreathHoldPhase.PREP_EXHALE, currentPrepCycle, plan.prepExhaleMs)
        BreathHoldPhase.PREP_EXHALE -> if (currentPrepCycle < plan.prepCycles) {
            PrepTransition(BreathHoldPhase.PREP_INHALE, currentPrepCycle + 1, plan.prepInhaleMs)
        } else {
            PrepTransition(BreathHoldPhase.DEEP_BREATH, plan.prepCycles, plan.deepBreathDurationMs.coerceAtLeast(1L))
        }
        BreathHoldPhase.DEEP_BREATH -> PrepTransition(BreathHoldPhase.HOLDING, plan.prepCycles, Long.MAX_VALUE)
        BreathHoldPhase.HOLDING, BreathHoldPhase.IDLE, BreathHoldPhase.COMPLETED ->
            PrepTransition(BreathHoldPhase.HOLDING, plan.prepCycles, Long.MAX_VALUE)
    }
}
