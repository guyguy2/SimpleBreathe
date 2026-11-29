package com.happypuppy.simplebreathe.domain.engine

import app.cash.turbine.test
import com.happypuppy.simplebreathe.core.time.MonotonicClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeMonotonicClock(var nowMs: Long = 10_000L) : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = nowMs
    fun advanceBy(deltaMs: Long) {
        nowMs += deltaMs
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BreathingSessionEngineTest {

    @Test
    fun `equal breathing skips zero holds and emits exact phase sequence and completion`() = runTest {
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

            // Cycle 1: INHALE -> EXHALE (skipping HOLD_IN)
            clock.advanceBy(4_000L)
            engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.EXHALE), awaitItem())

            // Cycle 1 -> Cycle 2: EXHALE -> INHALE (skipping HOLD_OUT)
            clock.advanceBy(4_000L)
            engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.INHALE), awaitItem())
            assertEquals(2, engine.state.value.currentCycle)

            // Cycle 2: INHALE -> EXHALE
            clock.advanceBy(4_000L)
            engine.tick()
            assertEquals(BreathingSessionEvent.PhaseEntered(SessionPhase.EXHALE), awaitItem())

            // Cycle 2 complete -> COMPLETED + SessionCompleted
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
    fun `box breathing visits all four phases and startInstantly skips intro`() = runTest {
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
    fun `4-7-8 breathing includes HOLD_IN and skips HOLD_OUT`() = runTest {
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
    fun `pause and resume produces zero timing drift`() = runTest {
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

        // Advance 1.5s into 4s inhale
        clock.advanceBy(1_500L)
        engine.tick()
        assertEquals(0.375f, engine.state.value.phaseProgress, 0.001f)
        assertEquals(3, engine.state.value.remainingPhaseSeconds)

        // Pause for 120 seconds
        engine.pause()
        assertTrue(engine.state.value.isPaused)
        clock.advanceBy(120_000L)
        engine.tick()
        assertEquals(SessionPhase.INHALE, engine.state.value.phase)
        assertEquals(0.375f, engine.state.value.phaseProgress, 0.001f)

        // Resume and advance 2.4s (total 3.9s -> still in INHALE)
        engine.resume()
        assertFalse(engine.state.value.isPaused)
        clock.advanceBy(2_400L)
        engine.tick()
        assertEquals(SessionPhase.INHALE, engine.state.value.phase)
        assertEquals(1, engine.state.value.remainingPhaseSeconds)

        // Advance final 100ms -> transitions cleanly to EXHALE
        clock.advanceBy(100L)
        engine.tick()
        assertEquals(SessionPhase.EXHALE, engine.state.value.phase)
        assertEquals(0f, engine.state.value.phaseProgress, 0.001f)
    }

    @Test
    fun `cancel mid-session resets to IDLE and never emits SessionCompleted`() = runTest {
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
}
