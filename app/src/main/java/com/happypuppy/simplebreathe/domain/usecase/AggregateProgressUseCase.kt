package com.happypuppy.simplebreathe.domain.usecase

import com.happypuppy.simplebreathe.domain.model.ProgressBucket
import com.happypuppy.simplebreathe.domain.model.ProgressPeriod
import com.happypuppy.simplebreathe.domain.model.ProgressSummary
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.SessionRecord
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

class AggregateProgressUseCase {

    operator fun invoke(
        records: List<SessionRecord>,
        kind: SessionKind,
        period: ProgressPeriod,
        anchorDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
    ): ProgressSummary {
        val (rangeStartDate, rangeEndExclusiveDate, rangeLabel, bucketLabels) =
            resolveRange(period, anchorDate, locale)

        val rangeStartMs = rangeStartDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val rangeEndMs = rangeEndExclusiveDate.atStartOfDay(zoneId).toInstant().toEpochMilli()

        val filtered = records.filter { record ->
            record.kind == kind &&
                record.completedAtEpochMs >= rangeStartMs &&
                record.completedAtEpochMs < rangeEndMs
        }

        val totals = DoubleArray(bucketLabels.size)
        val counts = IntArray(bucketLabels.size)
        val maxes = DoubleArray(bucketLabels.size)

        for (record in filtered) {
            val zoned = Instant.ofEpochMilli(record.completedAtEpochMs).atZone(zoneId)
            val bucketIndex = when (period) {
                ProgressPeriod.DAY -> zoned.hour
                ProgressPeriod.WEEK -> zoned.dayOfWeek.value - 1
                ProgressPeriod.MONTH -> zoned.dayOfMonth - 1
                ProgressPeriod.YEAR -> zoned.monthValue - 1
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

    fun shiftAnchorDate(anchorDate: LocalDate, period: ProgressPeriod, delta: Long): LocalDate =
        when (period) {
            ProgressPeriod.DAY -> anchorDate.plusDays(delta)
            ProgressPeriod.WEEK -> anchorDate.plusWeeks(delta)
            ProgressPeriod.MONTH -> anchorDate.plusMonths(delta)
            ProgressPeriod.YEAR -> anchorDate.plusYears(delta)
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
        locale: Locale,
    ): ResolvedRange = when (period) {
        ProgressPeriod.DAY -> {
            val fmt = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
            ResolvedRange(
                startDate = anchorDate,
                endExclusiveDate = anchorDate.plusDays(1),
                label = anchorDate.format(fmt),
                bucketLabels = (0..23).map { hour -> "%02d".format(locale, hour) },
            )
        }

        ProgressPeriod.WEEK -> {
            val monday = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val sunday = monday.plusDays(6)
            val startFmt = DateTimeFormatter.ofPattern("MMM d", locale)
            val endFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
            val labels = DayOfWeek.entries.map { dow ->
                dow.getDisplayName(TextStyle.SHORT, locale)
            }
            ResolvedRange(
                startDate = monday,
                endExclusiveDate = monday.plusDays(7),
                label = "${monday.format(startFmt)} - ${sunday.format(endFmt)}",
                bucketLabels = labels,
            )
        }

        ProgressPeriod.MONTH -> {
            val ym = YearMonth.from(anchorDate)
            val fmt = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
            ResolvedRange(
                startDate = ym.atDay(1),
                endExclusiveDate = ym.plusMonths(1).atDay(1),
                label = ym.format(fmt),
                bucketLabels = (1..ym.lengthOfMonth()).map { it.toString() },
            )
        }

        ProgressPeriod.YEAR -> {
            val start = LocalDate.of(anchorDate.year, 1, 1)
            val labels = Month.entries.map { month ->
                month.getDisplayName(TextStyle.NARROW, locale)
            }
            ResolvedRange(
                startDate = start,
                endExclusiveDate = start.plusYears(1),
                label = anchorDate.year.toString(),
                bucketLabels = labels,
            )
        }
    }
}
