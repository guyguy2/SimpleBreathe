package com.happypuppy.simplebreathe.domain.usecase

import com.happypuppy.simplebreathe.core.time.formatDayLabel
import com.happypuppy.simplebreathe.core.time.formatMonthYearLabel
import com.happypuppy.simplebreathe.core.time.formatWeekRangeLabel
import com.happypuppy.simplebreathe.core.time.narrowMonthLabels
import com.happypuppy.simplebreathe.core.time.shortWeekdayLabels
import com.happypuppy.simplebreathe.domain.model.ProgressBucket
import com.happypuppy.simplebreathe.domain.model.ProgressPeriod
import com.happypuppy.simplebreathe.domain.model.ProgressSummary
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.SessionRecord
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class AggregateProgressUseCase {

    operator fun invoke(
        records: List<SessionRecord>,
        kind: SessionKind,
        period: ProgressPeriod,
        anchorDate: LocalDate,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): ProgressSummary {
        val (rangeStartDate, rangeEndExclusiveDate, rangeLabel, bucketLabels) =
            resolveRange(period, anchorDate)

        val rangeStartMs = rangeStartDate.atStartOfDayIn(timeZone).toEpochMilliseconds()
        val rangeEndMs = rangeEndExclusiveDate.atStartOfDayIn(timeZone).toEpochMilliseconds()

        val filtered = records.filter { record ->
            record.kind == kind &&
                record.completedAtEpochMs >= rangeStartMs &&
                record.completedAtEpochMs < rangeEndMs
        }

        val totals = DoubleArray(bucketLabels.size)
        val counts = IntArray(bucketLabels.size)
        val maxes = DoubleArray(bucketLabels.size)

        for (record in filtered) {
            val localDateTime = Instant.fromEpochMilliseconds(record.completedAtEpochMs)
                .toLocalDateTime(timeZone)
            val bucketIndex = when (period) {
                ProgressPeriod.DAY -> localDateTime.hour
                ProgressPeriod.WEEK -> localDateTime.dayOfWeek.ordinal
                ProgressPeriod.MONTH -> localDateTime.day - 1
                ProgressPeriod.YEAR -> localDateTime.month.ordinal
            }
            if (bucketIndex in bucketLabels.indices) {
                totals[bucketIndex] += record.durationSeconds
                counts[bucketIndex] += 1
                if (record.durationSeconds > maxes[bucketIndex]) {
                    maxes[bucketIndex] = record.durationSeconds
                }
            }
        }

        val buckets = bucketLabels.mapIndexed { idx, label ->
            ProgressBucket(
                index = idx,
                label = label,
                totalDurationSeconds = totals[idx],
                sessionCount = counts[idx],
                maxDurationSeconds = maxes[idx],
            )
        }

        val totalSessions = filtered.size
        val totalDuration = filtered.sumOf { it.durationSeconds }
        val avgDuration = if (totalSessions > 0) totalDuration / totalSessions else 0.0
        val longestDuration = filtered.maxOfOrNull { it.durationSeconds } ?: 0.0

        return ProgressSummary(
            period = period,
            rangeLabel = rangeLabel,
            totalSessions = totalSessions,
            totalDurationSeconds = totalDuration,
            averageDurationSeconds = avgDuration,
            longestDurationSeconds = longestDuration,
            buckets = buckets,
        )
    }

    fun shiftAnchorDate(anchorDate: LocalDate, period: ProgressPeriod, delta: Long): LocalDate {
        val steps = delta.toInt()
        return when (period) {
            ProgressPeriod.DAY -> anchorDate.plus(steps, DateTimeUnit.DAY)
            ProgressPeriod.WEEK -> anchorDate.plus(steps, DateTimeUnit.WEEK)
            ProgressPeriod.MONTH -> anchorDate.plus(steps, DateTimeUnit.MONTH)
            ProgressPeriod.YEAR -> anchorDate.plus(steps, DateTimeUnit.YEAR)
        }
    }

    private data class ResolvedRange(
        val startDate: LocalDate,
        val endExclusiveDate: LocalDate,
        val label: String,
        val bucketLabels: List<String>,
    )

    private fun resolveRange(
        period: ProgressPeriod,
        anchorDate: LocalDate,
    ): ResolvedRange = when (period) {
        ProgressPeriod.DAY -> {
            ResolvedRange(
                startDate = anchorDate,
                endExclusiveDate = anchorDate.plus(1, DateTimeUnit.DAY),
                label = formatDayLabel(anchorDate),
                bucketLabels = (0..23).map { hour -> hour.toString().padStart(2, '0') },
            )
        }

        ProgressPeriod.WEEK -> {
            val mondayOffset = anchorDate.dayOfWeek.ordinal
            val monday = anchorDate.minus(mondayOffset, DateTimeUnit.DAY)
            val sunday = monday.plus(6, DateTimeUnit.DAY)
            ResolvedRange(
                startDate = monday,
                endExclusiveDate = monday.plus(7, DateTimeUnit.DAY),
                label = formatWeekRangeLabel(monday, sunday),
                bucketLabels = shortWeekdayLabels(),
            )
        }

        ProgressPeriod.MONTH -> {
            val startOfMonth = LocalDate(anchorDate.year, anchorDate.month.number, 1)
            val startOfNextMonth = startOfMonth.plus(1, DateTimeUnit.MONTH)
            val daysInMonth = startOfMonth.daysUntil(startOfNextMonth)
            ResolvedRange(
                startDate = startOfMonth,
                endExclusiveDate = startOfNextMonth,
                label = formatMonthYearLabel(anchorDate.year, anchorDate.month.number),
                bucketLabels = (1..daysInMonth).map { it.toString() },
            )
        }

        ProgressPeriod.YEAR -> {
            val start = LocalDate(anchorDate.year, 1, 1)
            ResolvedRange(
                startDate = start,
                endExclusiveDate = start.plus(1, DateTimeUnit.YEAR),
                label = anchorDate.year.toString(),
                bucketLabels = narrowMonthLabels(),
            )
        }
    }
}
