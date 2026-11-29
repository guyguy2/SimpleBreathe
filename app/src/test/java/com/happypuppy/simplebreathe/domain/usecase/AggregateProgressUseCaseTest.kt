package com.happypuppy.simplebreathe.domain.usecase

import com.happypuppy.simplebreathe.domain.model.ProgressPeriod
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.SessionRecord
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AggregateProgressUseCaseTest {

    private val useCase = AggregateProgressUseCase()
    private val utc = ZoneId.of("UTC")

    private fun record(
        dt: LocalDateTime,
        seconds: Double,
        kind: SessionKind = SessionKind.BREATHING,
    ): SessionRecord = SessionRecord(
        exerciseName = if (kind == SessionKind.BREATHING) "Equal Breathing" else "Breath Hold Test",
        kind = kind,
        durationSeconds = seconds,
        completedAtEpochMs = dt.atZone(utc).toInstant().toEpochMilli(),
    )

    @Test
    fun `day period produces 24 hourly buckets and separates session kinds`() {
        val date = LocalDate.of(2026, 11, 29)
        val records = listOf(
            record(date.atTime(8, 15), 120.0, SessionKind.BREATHING),
            record(date.atTime(8, 45), 60.0, SessionKind.BREATHING),
            record(date.atTime(21, 5), 180.0, SessionKind.BREATHING),
            record(date.atTime(9, 0), 45.0, SessionKind.BREATH_HOLD_TEST),
            record(date.minusDays(1).atTime(23, 59), 300.0, SessionKind.BREATHING),
        )

        val summary = useCase(
            records = records,
            kind = SessionKind.BREATHING,
            period = ProgressPeriod.DAY,
            anchorDate = date,
            zoneId = utc,
            locale = Locale.US,
        )

        assertEquals(24, summary.buckets.size)
        assertEquals(3, summary.totalSessions)
        assertEquals(360.0, summary.totalDurationSeconds, 0.001)
        assertEquals(120.0, summary.averageDurationSeconds, 0.001)
        assertEquals(180.0, summary.longestDurationSeconds, 0.001)
        assertEquals(180.0, summary.buckets[8].totalDurationSeconds, 0.001)
        assertEquals(2, summary.buckets[8].sessionCount)
        assertEquals(180.0, summary.buckets[21].totalDurationSeconds, 0.001)
        assertEquals(0.0, summary.buckets[9].totalDurationSeconds, 0.001)
    }

    @Test
    fun `week period produces 7 Monday-through-Sunday buckets`() {
        // 2026-11-29 is Sunday -> ISO week is Mon Nov 23 .. Sun Nov 29
        val sunday = LocalDate.of(2026, 11, 29)
        val records = listOf(
            record(LocalDate.of(2026, 11, 23).atTime(7, 0), 80.0),
            record(LocalDate.of(2026, 11, 29).atTime(22, 0), 100.0),
            // Outside ISO week (previous Sunday)
            record(LocalDate.of(2026, 11, 22).atTime(23, 0), 500.0),
        )

        val summary = useCase(
            records = records,
            kind = SessionKind.BREATHING,
            period = ProgressPeriod.WEEK,
            anchorDate = sunday,
            zoneId = utc,
            locale = Locale.US,
        )

        assertEquals(7, summary.buckets.size)
        assertEquals(2, summary.totalSessions)
        assertEquals(80.0, summary.buckets[0].totalDurationSeconds, 0.001)
        assertEquals(100.0, summary.buckets[6].totalDurationSeconds, 0.001)
    }

    @Test
    fun `month period matches calendar month length including leap year February`() {
        val febLeap = LocalDate.of(2024, 2, 15)
        val summaryLeap = useCase(
            records = listOf(record(LocalDate.of(2024, 2, 29).atTime(12, 0), 55.0, SessionKind.BREATH_HOLD_TEST)),
            kind = SessionKind.BREATH_HOLD_TEST,
            period = ProgressPeriod.MONTH,
            anchorDate = febLeap,
            zoneId = utc,
            locale = Locale.US,
        )
        assertEquals(29, summaryLeap.buckets.size)
        assertEquals(55.0, summaryLeap.buckets[28].maxDurationSeconds, 0.001)
        assertEquals(55.0, summaryLeap.longestDurationSeconds, 0.001)

        val febCommon = LocalDate.of(2026, 2, 10)
        val summaryCommon = useCase(
            records = emptyList(),
            kind = SessionKind.BREATHING,
            period = ProgressPeriod.MONTH,
            anchorDate = febCommon,
            zoneId = utc,
            locale = Locale.US,
        )
        assertEquals(28, summaryCommon.buckets.size)
    }

    @Test
    fun `year period produces 12 monthly buckets`() {
        val anchor = LocalDate.of(2026, 6, 1)
        val records = listOf(
            record(LocalDate.of(2026, 1, 10).atTime(10, 0), 100.0),
            record(LocalDate.of(2026, 12, 31).atTime(23, 59), 200.0),
            record(LocalDate.of(2025, 12, 31).atTime(23, 59), 999.0),
        )

        val summary = useCase(
            records = records,
            kind = SessionKind.BREATHING,
            period = ProgressPeriod.YEAR,
            anchorDate = anchor,
            zoneId = utc,
            locale = Locale.US,
        )

        assertEquals(12, summary.buckets.size)
        assertEquals(2, summary.totalSessions)
        assertEquals(100.0, summary.buckets[0].totalDurationSeconds, 0.001)
        assertEquals(200.0, summary.buckets[11].totalDurationSeconds, 0.001)
    }

    @Test
    fun `shiftAnchorDate moves correctly for all periods`() {
        val base = LocalDate.of(2026, 11, 29)
        assertEquals(LocalDate.of(2026, 11, 28), useCase.shiftAnchorDate(base, ProgressPeriod.DAY, -1))
        assertEquals(LocalDate.of(2026, 12, 6), useCase.shiftAnchorDate(base, ProgressPeriod.WEEK, 1))
        assertEquals(LocalDate.of(2026, 10, 29), useCase.shiftAnchorDate(base, ProgressPeriod.MONTH, -1))
        assertEquals(LocalDate.of(2027, 11, 29), useCase.shiftAnchorDate(base, ProgressPeriod.YEAR, 1))
    }
}
