package com.happypuppy.simplebreathe.domain.usecase

import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.SessionRecord
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateStreakUseCaseTest {

    private val useCase = CalculateStreakUseCase()
    private val utc = ZoneId.of("UTC")

    private fun recordAt(dateTime: LocalDateTime, zone: ZoneId = utc): SessionRecord =
        SessionRecord(
            exerciseName = "Box Breathing",
            kind = SessionKind.BREATHING,
            durationSeconds = 128.0,
            completedAtEpochMs = dateTime.atZone(zone).toInstant().toEpochMilli(),
        )

    @Test
    fun `empty records returns zero streaks`() {
        val result = useCase(emptyList(), zoneId = utc, today = LocalDate.of(2026, 11, 29))
        assertEquals(0, result.currentStreak)
        assertEquals(0, result.longestStreak)
    }

    @Test
    fun `single session today produces streak of one`() {
        val today = LocalDate.of(2026, 11, 29)
        val records = listOf(recordAt(today.atTime(9, 0)))

        val result = useCase(records, zoneId = utc, today = today)
        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
    }

    @Test
    fun `multiple sessions on same day count as one streak day`() {
        val today = LocalDate.of(2026, 11, 29)
        val records = listOf(
            recordAt(today.atTime(8, 0)),
            recordAt(today.atTime(14, 30)),
            recordAt(today.minusDays(1).atTime(21, 0)),
        )

        val result = useCase(records, zoneId = utc, today = today)
        assertEquals(2, result.currentStreak)
        assertEquals(2, result.longestStreak)
    }

    @Test
    fun `streak stays alive if most recent session was yesterday`() {
        val today = LocalDate.of(2026, 11, 29)
        val records = listOf(
            recordAt(today.minusDays(1).atTime(19, 0)),
            recordAt(today.minusDays(2).atTime(19, 0)),
            recordAt(today.minusDays(3).atTime(19, 0)),
        )

        val result = useCase(records, zoneId = utc, today = today)
        assertEquals(3, result.currentStreak)
        assertEquals(3, result.longestStreak)
    }

    @Test
    fun `gap of two days resets current streak while preserving longest`() {
        val today = LocalDate.of(2026, 11, 29)
        val records = listOf(
            recordAt(today.minusDays(2).atTime(10, 0)),
            recordAt(today.minusDays(3).atTime(10, 0)),
            recordAt(today.minusDays(4).atTime(10, 0)),
            recordAt(today.minusDays(5).atTime(10, 0)),
        )

        val result = useCase(records, zoneId = utc, today = today)
        assertEquals(0, result.currentStreak)
        assertEquals(4, result.longestStreak)
    }

    @Test
    fun `historical longest streak exceeds current streak`() {
        val today = LocalDate.of(2026, 11, 29)
        val records = listOf(
            // Current 2-day streak
            recordAt(today.atTime(8, 0)),
            recordAt(today.minusDays(1).atTime(8, 0)),
            // Older 5-day streak
            recordAt(today.minusDays(10).atTime(8, 0)),
            recordAt(today.minusDays(11).atTime(8, 0)),
            recordAt(today.minusDays(12).atTime(8, 0)),
            recordAt(today.minusDays(13).atTime(8, 0)),
            recordAt(today.minusDays(14).atTime(8, 0)),
        )

        val result = useCase(records, zoneId = utc, today = today)
        assertEquals(2, result.currentStreak)
        assertEquals(5, result.longestStreak)
    }

    @Test
    fun `midnight and timezone boundary buckets sessions into local calendar days`() {
        val chicago = ZoneId.of("America/Chicago") // UTC-6 in November
        // 2026-11-29 05:30 UTC == 2026-11-28 23:30 Chicago
        // 2026-11-29 06:30 UTC == 2026-11-29 00:30 Chicago
        val lateYesterday = recordAt(LocalDateTime.of(2026, 11, 29, 5, 30), zone = utc)
        val earlyToday = recordAt(LocalDateTime.of(2026, 11, 29, 6, 30), zone = utc)

        val chicagoStats = useCase(
            records = listOf(lateYesterday, earlyToday),
            zoneId = chicago,
            today = LocalDate.of(2026, 11, 29),
        )
        assertEquals(2, chicagoStats.currentStreak)
        assertEquals(2, chicagoStats.longestStreak)

        val utcStats = useCase(
            records = listOf(lateYesterday, earlyToday),
            zoneId = utc,
            today = LocalDate.of(2026, 11, 29),
        )
        assertEquals(1, utcStats.currentStreak)
        assertEquals(1, utcStats.longestStreak)
    }
}
