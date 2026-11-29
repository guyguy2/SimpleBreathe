package com.happypuppy.simplebreathe.domain.usecase

import com.happypuppy.simplebreathe.domain.model.SessionRecord
import com.happypuppy.simplebreathe.domain.model.StreakStats
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class CalculateStreakUseCase {

    operator fun invoke(
        records: List<SessionRecord>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId),
    ): StreakStats {
        if (records.isEmpty()) return StreakStats(currentStreak = 0, longestStreak = 0)

        val distinctDatesAsc = records
            .map { Instant.ofEpochMilli(it.completedAtEpochMs).atZone(zoneId).toLocalDate() }
            .distinct()
            .sorted()

        if (distinctDatesAsc.isEmpty()) return StreakStats(currentStreak = 0, longestStreak = 0)

        var longest = 1
        var run = 1
        for (i in 1 until distinctDatesAsc.size) {
            if (distinctDatesAsc[i] == distinctDatesAsc[i - 1].plusDays(1)) {
                run += 1
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }

        val datesDesc = distinctDatesAsc.asReversed()
        val mostRecent = datesDesc.first()
        val yesterday = today.minusDays(1)
        val current = if (mostRecent != today && mostRecent != yesterday) {
            0
        } else {
            var count = 1
            var expected = mostRecent.minusDays(1)
            for (i in 1 until datesDesc.size) {
                if (datesDesc[i] == expected) {
                    count += 1
                    expected = expected.minusDays(1)
                } else {
                    break
                }
            }
            count
        }

        return StreakStats(currentStreak = current, longestStreak = longest)
    }
}
