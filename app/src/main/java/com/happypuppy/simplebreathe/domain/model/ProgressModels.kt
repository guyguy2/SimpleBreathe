package com.happypuppy.simplebreathe.domain.model

data class StreakStats(
    val currentStreak: Int,
    val longestStreak: Int,
)

enum class ProgressPeriod {
    DAY,
    WEEK,
    MONTH,
    YEAR,
}

data class ProgressBucket(
    val index: Int,
    val label: String,
    val totalDurationSeconds: Double,
    val sessionCount: Int,
    val maxDurationSeconds: Double,
)

data class ProgressSummary(
    val period: ProgressPeriod,
    val rangeLabel: String,
    val totalSessions: Int,
    val totalDurationSeconds: Double,
    val averageDurationSeconds: Double,
    val longestDurationSeconds: Double,
    val buckets: List<ProgressBucket>,
)
