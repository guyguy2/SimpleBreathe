package com.happypuppy.simplebreathe.domain.usecase

import com.happypuppy.simplebreathe.domain.model.ProgressPeriod
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.SessionRecord
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class AggregateProgressUseCaseTest {

    private val useCase = AggregateProgressUseCase()
    private val utc = TimeZone.UTC

    private fun record(
        dt: LocalDateTime,
        seconds: Double,
        kind: SessionKind = SessionKind.BREATHING,
    ): SessionRecord = SessionRecord(
        exerciseName = if (kind == SessionKind.BREATHING) "Equal Breathing" else "Breath Hold Test",
        kind = kind,
        durationSeconds = seconds,
        completedAtEpochMs = dt.toInstant(utc).toEpochMilliseconds(),
    )

    @Test
    fun dayPeriodProduces24HourlyBucketsAndSeparatesSessionKinds() {
        val date = LocalDate(2026, 11, 29)
        val prev = date.minus(1, DateTimeUnit.DAY)
        val records = listOf(
            record(LocalDateTime(date.year, date.month, date.day, 8, 15), 120.0, SessionKind.BREATHING),
            record(LocalDateTime(date.year, date.month, date.day, 8, 45), 60.0, SessionKind.BREATHING),
            record(LocalDateTime(date.year, date.month, date.day, 21, 5), 180.0, SessionKind.BREATHING),
            record(LocalDateTime(date.year, date.month, date.day, 9, 0), 45.0, SessionKind.BREATH_HOLD_TEST),
            record(LocalDateTime(prev.year, prev.month, prev.day, 23, 59), 300.0, SessionKind.BREATHING),
        )

        val summary = useCase(
            records = records,
            kind = SessionKind.BREATHING,
            period = ProgressPeriod.DAY,
            anchorDate = date,
            timeZone = utc,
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
    fun weekPeriodProduces7MondayThroughSundayBuckets() {
        val sunday = LocalDate(2026, 11, 29)
        val records = listOf(
            record(LocalDateTime(2026, 11, 23, 7, 0), 80.0),
            record(LocalDateTime(2026, 11, 29, 22, 0), 100.0),
            record(LocalDateTime(2026, 11, 22, 23, 0), 500.0),
        )

        val summary = useCase(
            records = records,
            kind = SessionKind.BREATHING,
            period = ProgressPeriod.WEEK,
            anchorDate = sunday,
            timeZone = utc,
        )

        assertEquals(7, summary.buckets.size)
        assertEquals(2, summary.totalSessions)
        assertEquals(80.0, summary.buckets[0].totalDurationSeconds, 0.001)
        assertEquals(100.0, summary.buckets[6].totalDurationSeconds, 0.001)
    }

    @Test
    fun monthPeriodMatchesCalendarMonthLengthIncludingLeapYearFebruary() {
        val febLeap = LocalDate(2024, 2, 15)
        val summaryLeap = useCase(
            records = listOf(record(LocalDateTime(2024, 2, 29, 12, 0), 55.0, SessionKind.BREATH_HOLD_TEST)),
            kind = SessionKind.BREATH_HOLD_TEST,
            period = ProgressPeriod.MONTH,
            anchorDate = febLeap,
            timeZone = utc,
        )
        assertEquals(29, summaryLeap.buckets.size)
        assertEquals(55.0, summaryLeap.buckets[28].maxDurationSeconds, 0.001)
        assertEquals(55.0, summaryLeap.longestDurationSeconds, 0.001)

        val febCommon = LocalDate(2026, 2, 10)
        val summaryCommon = useCase(
            records = emptyList(),
            kind = SessionKind.BREATHING,
            period = ProgressPeriod.MONTH,
            anchorDate = febCommon,
            timeZone = utc,
        )
        assertEquals(28, summaryCommon.buckets.size)
    }

    @Test
    fun yearPeriodProduces12MonthlyBuckets() {
        val anchor = LocalDate(2026, 6, 1)
        val records = listOf(
            record(LocalDateTime(2026, 1, 10, 10, 0), 100.0),
            record(LocalDateTime(2026, 12, 31, 23, 59), 200.0),
            record(LocalDateTime(2025, 12, 31, 23, 59), 999.0),
        )

        val summary = useCase(
            records = records,
            kind = SessionKind.BREATHING,
            period = ProgressPeriod.YEAR,
            anchorDate = anchor,
            timeZone = utc,
        )

        assertEquals(12, summary.buckets.size)
        assertEquals(2, summary.totalSessions)
        assertEquals(100.0, summary.buckets[0].totalDurationSeconds, 0.001)
        assertEquals(200.0, summary.buckets[11].totalDurationSeconds, 0.001)
    }

    @Test
    fun shiftAnchorDateMovesCorrectlyForAllPeriods() {
        val base = LocalDate(2026, 11, 29)
        assertEquals(LocalDate(2026, 11, 28), useCase.shiftAnchorDate(base, ProgressPeriod.DAY, -1))
        assertEquals(LocalDate(2026, 12, 6), useCase.shiftAnchorDate(base, ProgressPeriod.WEEK, 1))
        assertEquals(LocalDate(2026, 10, 29), useCase.shiftAnchorDate(base, ProgressPeriod.MONTH, -1))
        assertEquals(LocalDate(2027, 11, 29), useCase.shiftAnchorDate(base, ProgressPeriod.YEAR, 1))
    }
}
