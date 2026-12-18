package com.happypuppy.simplebreathe.domain.usecase

import com.happypuppy.simplebreathe.core.time.currentLocalDate
import com.happypuppy.simplebreathe.domain.model.SessionRecord
import com.happypuppy.simplebreathe.domain.model.StreakStats
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class CalculateStreakUseCase {

    operator fun invoke(
        records: List<SessionRecord>,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        today: LocalDate = currentLocalDate(timeZone),
    ): StreakStats {
        if (records.isEmpty()) return StreakStats(currentStreak = 0, longestStreak = 0)

        val distinctDatesAsc = records
            .map { Instant.fromEpochMilliseconds(it.completedAtEpochMs).toLocalDateTime(timeZone).date }
            .distinct()
            .sorted()

        if (distinctDatesAsc.isEmpty()) return StreakStats(currentStreak = 0, longestStreak = 0)

        var longest = 1
        var run = 1
        for (i in 1 until distinctDatesAsc.size) {
            if (distinctDatesAsc[i] == distinctDatesAsc[i - 1].plus(1, DateTimeUnit.DAY)) {
                run += 1
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }

        val datesDesc = distinctDatesAsc.asReversed()
        val mostRecent = datesDesc.first()
        val yesterday = today.minus(1, DateTimeUnit.DAY)
        val current = if (mostRecent != today && mostRecent != yesterday) {
            0
        } else {
            var count = 1
            var expected = mostRecent.minus(1, DateTimeUnit.DAY)
            for (i in 1 until datesDesc.size) {
                if (datesDesc[i] == expected) {
                    count += 1
                    expected = expected.minus(1, DateTimeUnit.DAY)
                } else {
                    break
                }
            }
            count
        }

        return StreakStats(currentStreak = current, longestStreak = longest)
    }
}
