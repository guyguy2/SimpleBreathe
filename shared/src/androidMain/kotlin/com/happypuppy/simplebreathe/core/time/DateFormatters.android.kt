package com.happypuppy.simplebreathe.core.time

import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

private fun calendarForDate(year: Int, monthNumber: Int, day: Int): Date {
    val cal = Calendar.getInstance()
    cal.clear()
    cal.set(year, monthNumber - 1, day, 12, 0, 0)
    return cal.time
}

actual fun formatDayLabel(date: LocalDate): String {
    val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return fmt.format(calendarForDate(date.year, date.month.number, date.day))
}

actual fun formatWeekRangeLabel(startDate: LocalDate, endDate: LocalDate): String {
    val locale = Locale.getDefault()
    val startFmt = SimpleDateFormat("MMM d", locale)
    val endFmt = SimpleDateFormat("MMM d, yyyy", locale)
    val start = startFmt.format(calendarForDate(startDate.year, startDate.month.number, startDate.day))
    val end = endFmt.format(calendarForDate(endDate.year, endDate.month.number, endDate.day))
    return "$start - $end"
}

actual fun formatMonthYearLabel(year: Int, monthNumber: Int): String {
    val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    return fmt.format(calendarForDate(year, monthNumber, 1))
}

actual fun formatSessionTimestamp(epochMs: Long): String {
    val fmt = SimpleDateFormat("MMM d, yyyy  HH:mm", Locale.getDefault())
    return fmt.format(Date(epochMs))
}

actual fun shortWeekdayLabels(): List<String> {
    val symbols = DateFormatSymbols.getInstance(Locale.getDefault()).shortWeekdays
    // DateFormatSymbols.shortWeekdays is 1-indexed starting with Sunday (1=Sun, 2=Mon..7=Sat).
    val mondayFirstOrder = listOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY,
    )
    return mondayFirstOrder.map { day ->
        symbols.getOrNull(day)?.takeIf { it.isNotBlank() } ?: day.toString()
    }
}

actual fun narrowMonthLabels(): List<String> {
    val symbols = DateFormatSymbols.getInstance(Locale.getDefault()).shortMonths
    return (0..11).map { idx ->
        symbols.getOrNull(idx)?.firstOrNull()?.uppercaseChar()?.toString() ?: (idx + 1).toString()
    }
}
