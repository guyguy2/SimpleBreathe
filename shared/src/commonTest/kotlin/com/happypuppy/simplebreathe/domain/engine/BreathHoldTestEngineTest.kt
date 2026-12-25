package com.happypuppy.simplebreathe.domain.engine

import app.cash.turbine.test
import com.happypuppy.simplebreathe.core.time.MonotonicClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class HoldFakeClock(var nowMs: Long = 1_000L) : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = nowMs
    fun advanceBy(deltaMs: Long) {
        nowMs += deltaMs
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BreathHoldTestEngineTest {

    @Test
    fun runsRelaxPrepCyclesDeepBreathHoldingStopwatchAndSavesExactDuration() = runTest {
        val clock = HoldFakeClock(0L)
        val fixedEpoch = 1_764_300_123_000L
        val engine = BreathHoldTestEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
            nowEpochMs = { fixedEpoch },
        )

        val plan = BreathHoldPlan(
            exerciseId = 4L,
            title = "Breath Hold Test",
            colorArgb = 0xFF2C6450L,
            prepCycles = 2,
            prepInhaleMs = 4_000L,
            prepExhaleMs = 4_000L,
            relaxDurationMs = 3_000L,
            deepBreathDurationMs = 3_000L,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = false)
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.RELAX), awaitItem())

            assertFalse(engine.stopAndSave())

            clock.advanceBy(3_000L); engine.tick()
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.PREP_INHALE), awaitItem())
            assertEquals(1, engine.state.value.currentPrepCycle)

            clock.advanceBy(4_000L); engine.tick()
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.PREP_EXHALE), awaitItem())

            clock.advanceBy(4_000L); engine.tick()
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.PREP_INHALE), awaitItem())
            assertEquals(2, engine.state.value.currentPrepCycle)

            clock.advanceBy(4_000L); engine.tick()
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.PREP_EXHALE), awaitItem())

            clock.advanceBy(4_000L); engine.tick()
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.DEEP_BREATH), awaitItem())

            clock.advanceBy(3_000L); engine.tick()
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.HOLDING), awaitItem())

            clock.advanceBy(42_350L)
            engine.tick()
            assertEquals(42_350L, engine.state.value.holdElapsedMs)

            assertTrue(engine.stopAndSave())
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.COMPLETED), awaitItem())
            val completed = awaitItem() as BreathHoldEvent.BreathHoldCompleted
            assertEquals(4L, completed.exerciseId)
            assertEquals(42.35, completed.durationSeconds, 0.001)
            assertEquals(fixedEpoch, completed.completedAtEpochMs)
            assertFalse(engine.state.value.isRunning)
        }
    }

    @Test
    fun zeroPrepCyclesWithStartInstantlyJumpsStraightToDeepBreathThenHolding() = runTest {
        val clock = HoldFakeClock(0L)
        val engine = BreathHoldTestEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
        val plan = BreathHoldPlan(
            exerciseId = 4L,
            title = "Breath Hold Test",
            colorArgb = 0L,
            prepCycles = 0,
            deepBreathDurationMs = 2_000L,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = true)
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.DEEP_BREATH), awaitItem())

            clock.advanceBy(2_000L); engine.tick()
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.HOLDING), awaitItem())
        }
    }

    @Test
    fun cancelDuringHoldingNeverEmitsCompletedEvent() = runTest {
        val clock = HoldFakeClock(0L)
        val engine = BreathHoldTestEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
        val plan = BreathHoldPlan(
            exerciseId = 4L,
            title = "Breath Hold Test",
            colorArgb = 0L,
            prepCycles = 0,
            deepBreathDurationMs = 1_000L,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = true)
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.DEEP_BREATH), awaitItem())

            clock.advanceBy(1_000L); engine.tick()
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.HOLDING), awaitItem())

            clock.advanceBy(15_000L); engine.tick()
            engine.cancel()
            assertEquals(BreathHoldPhase.IDLE, engine.state.value.phase)
            expectNoEvents()
        }
    }

    @Test
    fun multiPrepCatchUpTickCoalescesSkippedPhasesToHolding() = runTest {
        val clock = HoldFakeClock(0L)
        val engine = BreathHoldTestEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
        val plan = BreathHoldPlan(
            exerciseId = 4L,
            title = "Breath Hold Test",
            colorArgb = 0xFF2C6450L,
            prepCycles = 2,
            prepInhaleMs = 4_000L,
            prepExhaleMs = 4_000L,
            relaxDurationMs = 3_000L,
            deepBreathDurationMs = 3_000L,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = false)
            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.RELAX), awaitItem())

            // Total prep: RELAX (3s) + 2 x (4s + 4s) + DEEP_BREATH (3s) = 22s; jump 27s -> 5s into HOLDING.
            clock.advanceBy(27_000L)
            engine.tick()

            assertEquals(BreathHoldEvent.PhaseEntered(BreathHoldPhase.HOLDING), awaitItem())
            assertEquals(BreathHoldPhase.HOLDING, engine.state.value.phase)
            assertEquals(5_000L, engine.state.value.holdElapsedMs)
            assertTrue(engine.state.value.isRunning)
            expectNoEvents()
        }
    }
}
