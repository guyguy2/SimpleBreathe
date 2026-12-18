package com.happypuppy.simplebreathe.core.time

import kotlinx.datetime.LocalDate

expect fun formatDayLabel(date: LocalDate): String

expect fun formatWeekRangeLabel(startDate: LocalDate, endDate: LocalDate): String

expect fun formatMonthYearLabel(year: Int, monthNumber: Int): String

expect fun formatSessionTimestamp(epochMs: Long): String

expect fun shortWeekdayLabels(): List<String>

expect fun narrowMonthLabels(): List<String>
