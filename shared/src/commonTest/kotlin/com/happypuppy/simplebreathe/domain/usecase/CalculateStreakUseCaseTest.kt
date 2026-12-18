package com.happypuppy.simplebreathe.domain.usecase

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

class CalculateStreakUseCaseTest {

    private val useCase = CalculateStreakUseCase()
    private val utc = TimeZone.UTC

    private fun recordAt(dateTime: LocalDateTime, zone: TimeZone = utc): SessionRecord =
        SessionRecord(
            exerciseName = "Box Breathing",
            kind = SessionKind.BREATHING,
            durationSeconds = 128.0,
            completedAtEpochMs = dateTime.toInstant(zone).toEpochMilliseconds(),
        )

    private fun dateAt(date: LocalDate, hour: Int, minute: Int = 0): LocalDateTime =
        LocalDateTime(date.year, date.month, date.day, hour, minute)

    @Test
    fun emptyRecordsReturnsZeroStreaks() {
        val result = useCase(emptyList(), timeZone = utc, today = LocalDate(2026, 11, 29))
        assertEquals(0, result.currentStreak)
        assertEquals(0, result.longestStreak)
    }

    @Test
    fun singleSessionTodayProducesStreakOfOne() {
        val today = LocalDate(2026, 11, 29)
        val records = listOf(recordAt(dateAt(today, 9, 0)))

        val result = useCase(records, timeZone = utc, today = today)
        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
    }

    @Test
    fun multipleSessionsOnSameDayCountAsOneStreakDay() {
        val today = LocalDate(2026, 11, 29)
        val records = listOf(
            recordAt(dateAt(today, 8, 0)),
            recordAt(dateAt(today, 14, 30)),
            recordAt(dateAt(today.minus(1, DateTimeUnit.DAY), 21, 0)),
        )

        val result = useCase(records, timeZone = utc, today = today)
        assertEquals(2, result.currentStreak)
        assertEquals(2, result.longestStreak)
    }

    @Test
    fun streakStaysAliveIfMostRecentSessionWasYesterday() {
        val today = LocalDate(2026, 11, 29)
        val records = listOf(
            recordAt(dateAt(today.minus(1, DateTimeUnit.DAY), 19, 0)),
            recordAt(dateAt(today.minus(2, DateTimeUnit.DAY), 19, 0)),
            recordAt(dateAt(today.minus(3, DateTimeUnit.DAY), 19, 0)),
        )

        val result = useCase(records, timeZone = utc, today = today)
        assertEquals(3, result.currentStreak)
        assertEquals(3, result.longestStreak)
    }

    @Test
    fun gapOfTwoDaysResetsCurrentStreakWhilePreservingLongest() {
        val today = LocalDate(2026, 11, 29)
        val records = listOf(
            recordAt(dateAt(today.minus(2, DateTimeUnit.DAY), 10, 0)),
            recordAt(dateAt(today.minus(3, DateTimeUnit.DAY), 10, 0)),
            recordAt(dateAt(today.minus(4, DateTimeUnit.DAY), 10, 0)),
            recordAt(dateAt(today.minus(5, DateTimeUnit.DAY), 10, 0)),
        )

        val result = useCase(records, timeZone = utc, today = today)
        assertEquals(0, result.currentStreak)
        assertEquals(4, result.longestStreak)
    }

    @Test
    fun historicalLongestStreakExceedsCurrentStreak() {
        val today = LocalDate(2026, 11, 29)
        val records = listOf(
            recordAt(dateAt(today, 8, 0)),
            recordAt(dateAt(today.minus(1, DateTimeUnit.DAY), 8, 0)),
            recordAt(dateAt(today.minus(10, DateTimeUnit.DAY), 8, 0)),
            recordAt(dateAt(today.minus(11, DateTimeUnit.DAY), 8, 0)),
            recordAt(dateAt(today.minus(12, DateTimeUnit.DAY), 8, 0)),
            recordAt(dateAt(today.minus(13, DateTimeUnit.DAY), 8, 0)),
            recordAt(dateAt(today.minus(14, DateTimeUnit.DAY), 8, 0)),
        )

        val result = useCase(records, timeZone = utc, today = today)
        assertEquals(2, result.currentStreak)
        assertEquals(5, result.longestStreak)
    }

    @Test
    fun midnightAndTimezoneBoundaryBucketsSessionsIntoLocalCalendarDays() {
        val chicago = TimeZone.of("America/Chicago")
        val lateYesterday = recordAt(LocalDateTime(2026, 11, 29, 5, 30), zone = utc)
        val earlyToday = recordAt(LocalDateTime(2026, 11, 29, 6, 30), zone = utc)

        val chicagoStats = useCase(
            records = listOf(lateYesterday, earlyToday),
            timeZone = chicago,
            today = LocalDate(2026, 11, 29),
        )
        assertEquals(2, chicagoStats.currentStreak)
        assertEquals(2, chicagoStats.longestStreak)

        val utcStats = useCase(
            records = listOf(lateYesterday, earlyToday),
            timeZone = utc,
            today = LocalDate(2026, 11, 29),
        )
        assertEquals(1, utcStats.currentStreak)
        assertEquals(1, utcStats.longestStreak)
    }
}
