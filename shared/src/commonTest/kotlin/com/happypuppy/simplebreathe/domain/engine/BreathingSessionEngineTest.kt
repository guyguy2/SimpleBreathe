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

private class FakeMonotonicClock(var nowMs: Long = 10_000L) : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = nowMs
    fun advanceBy(deltaMs: Long) {
        nowMs += deltaMs
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BreathingSessionEngineTest {

    @Test
    fun equalBreathingSkipsZeroHoldsAndEmitsExactPhaseSequenceAndCompletion() = runTest {
        val clock = FakeMonotonicClock(1_000L)
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fixedEpoch = 1_764_300_000_000L
        val engine = BreathingSessionEngine(
            clock = clock,
            dispatcher = dispatcher,
            nowEpochMs = { fixedEpoch },
            tickIntervalMs = 50L,
        )

        val plan = BreathingStepPlan(
            exerciseId = 1L,
            title = "Equal Breathing",
            colorArgb = 0xFF1E5B63L,
            inhaleMs = 4_000L,
            holdAfterInhaleMs = 0L,
            exhaleMs = 4_000L,
            holdAfterExhaleMs = 0L,
            cycles = 2,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = false)
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.RELAX), awaitItem())
            assertEquals(SessionPhase.RELAX, engine.state.value.phase)

            clock.advanceBy(3_000L)
            engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.FOCUS), awaitItem())

            clock.advanceBy(3_000L)
            engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.INHALE), awaitItem())
            assertEquals(1, engine.state.value.currentCycle)

            clock.advanceBy(4_000L)
            engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.EXHALE), awaitItem())

            clock.advanceBy(4_000L)
            engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.INHALE), awaitItem())
            assertEquals(2, engine.state.value.currentCycle)

            clock.advanceBy(4_000L)
            engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.EXHALE), awaitItem())

            clock.advanceBy(4_000L)
            engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.COMPLETED), awaitItem())
            val completed = awaitItem() as BreathingSessionEvent.SessionCompleted
            assertEquals(1L, completed.exerciseId)
            assertEquals("Equal Breathing", completed.title)
            assertEquals(16.0, completed.durationSeconds, 0.001)
            assertEquals(fixedEpoch, completed.completedAtEpochMs)
            assertFalse(engine.state.value.isRunning)
            assertEquals(SessionPhase.COMPLETED, engine.state.value.phase)
        }
    }

    @Test
    fun boxBreathingVisitsAllFourPhasesAndStartInstantlySkipsIntro() = runTest {
        val clock = FakeMonotonicClock(0L)
        val engine = BreathingSessionEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
            nowEpochMs = { 100L },
        )

        val plan = BreathingStepPlan(
            exerciseId = 2L,
            title = "Box Breathing",
            colorArgb = 0xFF354F7AL,
            inhaleMs = 4_000L,
            holdAfterInhaleMs = 4_000L,
            exhaleMs = 4_000L,
            holdAfterExhaleMs = 4_000L,
            cycles = 1,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = true)
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.INHALE), awaitItem())
            assertEquals(1, engine.state.value.currentCycle)

            clock.advanceBy(4_000L); engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.HOLD_IN), awaitItem())

            clock.advanceBy(4_000L); engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.EXHALE), awaitItem())

            clock.advanceBy(4_000L); engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.HOLD_OUT), awaitItem())

            clock.advanceBy(4_000L); engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.COMPLETED), awaitItem())
            val completed = awaitItem() as BreathingSessionEvent.SessionCompleted
            assertEquals(16.0, completed.durationSeconds, 0.001)
        }
    }

    @Test
    fun fourSevenEightIncludesHoldInAndSkipsHoldOut() = runTest {
        val clock = FakeMonotonicClock(0L)
        val engine = BreathingSessionEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
            nowEpochMs = { 100L },
        )
        val plan = BreathingStepPlan(
            exerciseId = 3L,
            title = "4-7-8 Breathing",
            colorArgb = 0xFF5B4374L,
            inhaleMs = 4_000L,
            holdAfterInhaleMs = 7_000L,
            exhaleMs = 8_000L,
            holdAfterExhaleMs = 0L,
            cycles = 1,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = true)
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.INHALE), awaitItem())

            clock.advanceBy(4_000L); engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.HOLD_IN), awaitItem())

            clock.advanceBy(7_000L); engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.EXHALE), awaitItem())

            clock.advanceBy(8_000L); engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.COMPLETED), awaitItem())
            val completed = awaitItem() as BreathingSessionEvent.SessionCompleted
            assertEquals(19.0, completed.durationSeconds, 0.001)
        }
    }

    @Test
    fun pauseAndResumeProducesZeroTimingDrift() = runTest {
        val clock = FakeMonotonicClock(5_000L)
        val engine = BreathingSessionEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
            nowEpochMs = { 500L },
        )
        val plan = BreathingStepPlan(
            exerciseId = 1L,
            title = "Test",
            colorArgb = 0L,
            inhaleMs = 4_000L,
            exhaleMs = 4_000L,
            cycles = 1,
        )

        engine.start(backgroundScope, plan, startInstantly = true)

        clock.advanceBy(1_500L)
        engine.tick()
        assertEquals(0.375f, engine.state.value.phaseProgress, 0.001f)
        assertEquals(3, engine.state.value.remainingPhaseSeconds)

        engine.pause()
        assertTrue(engine.state.value.isPaused)
        clock.advanceBy(120_000L)
        engine.tick()
        assertEquals(SessionPhase.INHALE, engine.state.value.phase)
        assertEquals(0.375f, engine.state.value.phaseProgress, 0.001f)

        engine.resume()
        assertFalse(engine.state.value.isPaused)
        clock.advanceBy(2_400L)
        engine.tick()
        assertEquals(SessionPhase.INHALE, engine.state.value.phase)
        assertEquals(1, engine.state.value.remainingPhaseSeconds)

        clock.advanceBy(100L)
        engine.tick()
        assertEquals(SessionPhase.EXHALE, engine.state.value.phase)
        assertEquals(0f, engine.state.value.phaseProgress, 0.001f)
    }

    @Test
    fun cancelMidSessionResetsToIdleAndNeverEmitsSessionCompleted() = runTest {
        val clock = FakeMonotonicClock(0L)
        val engine = BreathingSessionEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
        val plan = BreathingStepPlan(
            exerciseId = 1L,
            title = "Cancel Test",
            colorArgb = 0L,
            inhaleMs = 2_000L,
            exhaleMs = 2_000L,
            cycles = 2,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = true)
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.INHALE), awaitItem())

            clock.advanceBy(1_000L)
            engine.tick()
            engine.cancel()

            assertEquals(SessionPhase.IDLE, engine.state.value.phase)
            assertFalse(engine.state.value.isRunning)
            expectNoEvents()
        }
    }

    @Test
    fun singleLongCatchUpJumpCoalescesSkippedPhasesAndDeliversCompletion() = runTest {
        val clock = FakeMonotonicClock(0L)
        val fixedEpoch = 1_764_300_999_000L
        val engine = BreathingSessionEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
            nowEpochMs = { fixedEpoch },
        )
        val plan = BreathingStepPlan(
            exerciseId = 9L,
            title = "Box Breathing 20",
            colorArgb = 0xFF354F7AL,
            inhaleMs = 4_000L,
            holdAfterInhaleMs = 4_000L,
            exhaleMs = 4_000L,
            holdAfterExhaleMs = 4_000L,
            cycles = 20,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = true)
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.INHALE), awaitItem())

            // Jump past all 80 phases (20 cycles x 4 phases) in a single catch-up tick.
            clock.advanceBy(plan.totalPlannedMs + 10_000L)
            engine.tick()

            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.COMPLETED), awaitItem())
            val completed = awaitItem() as BreathingSessionEvent.SessionCompleted
            assertEquals(9L, completed.exerciseId)
            assertEquals("Box Breathing 20", completed.title)
            assertEquals(plan.totalPlannedMs / 1000.0, completed.durationSeconds, 0.001)
            assertEquals(fixedEpoch, completed.completedAtEpochMs)
            assertEquals(SessionPhase.COMPLETED, engine.state.value.phase)
            assertFalse(engine.state.value.isRunning)
            expectNoEvents()
        }
    }

    @Test
    fun midSessionCatchUpJumpCoalescesIntermediatePhasesToSettledPhase() = runTest {
        val clock = FakeMonotonicClock(0L)
        val engine = BreathingSessionEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
        val plan = BreathingStepPlan(
            exerciseId = 10L,
            title = "Box Breathing",
            colorArgb = 0xFF354F7AL,
            inhaleMs = 4_000L,
            holdAfterInhaleMs = 4_000L,
            exhaleMs = 4_000L,
            holdAfterExhaleMs = 4_000L,
            cycles = 2,
        )

        engine.events.test {
            engine.start(backgroundScope, plan, startInstantly = true)
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.INHALE), awaitItem())

            // Skip INHALE (4s), HOLD_IN (4s), EXHALE (4s) and land 1s into HOLD_OUT.
            clock.advanceBy(13_000L)
            engine.tick()

            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.HOLD_OUT), awaitItem())
            assertEquals(SessionPhase.HOLD_OUT, engine.state.value.phase)
            assertEquals(1, engine.state.value.currentCycle)
            assertEquals(13_000L, engine.state.value.elapsedActiveMs)
            expectNoEvents()
        }
    }

    @Test
    fun repeatedPauseResumeTickAndCancelMaintainStateInvariants() = runTest {
        val clock = FakeMonotonicClock(1_000L)
        val engine = BreathingSessionEngine(
            clock = clock,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
        val plan = BreathingStepPlan(
            exerciseId = 11L,
            title = "Invariants",
            colorArgb = 0L,
            inhaleMs = 4_000L,
            exhaleMs = 4_000L,
            cycles = 2,
        )

        engine.start(backgroundScope, plan, startInstantly = true)

        // Resume before pause is a no-op.
        engine.resume()
        assertFalse(engine.state.value.isPaused)

        // Multiple pause/resume/tick cycles accumulate zero drift.
        clock.advanceBy(1_000L)
        engine.tick()
        engine.pause()
        engine.pause() // Idempotent second pause.
        assertTrue(engine.state.value.isPaused)
        clock.advanceBy(15_000L)
        engine.tick()
        assertEquals(1_000L, engine.state.value.elapsedActiveMs)

        engine.resume()
        engine.resume() // Idempotent second resume.
        assertFalse(engine.state.value.isPaused)
        clock.advanceBy(2_000L)
        engine.tick()
        assertEquals(SessionPhase.INHALE, engine.state.value.phase)
        assertEquals(3_000L, engine.state.value.elapsedActiveMs)

        engine.pause()
        clock.advanceBy(30_000L)
        engine.cancel()
        assertEquals(SessionPhase.IDLE, engine.state.value.phase)
        assertFalse(engine.state.value.isPaused)
        assertFalse(engine.state.value.isRunning)

        // Post-cancel operations are no-ops.
        clock.advanceBy(5_000L)
        engine.tick()
        engine.pause()
        engine.resume()
        assertEquals(SessionPhase.IDLE, engine.state.value.phase)
        assertFalse(engine.state.value.isRunning)
    }
}
