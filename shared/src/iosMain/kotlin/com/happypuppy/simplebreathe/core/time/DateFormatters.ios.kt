package com.happypuppy.simplebreathe.core.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSTimeZone
import platform.Foundation.currentLocale
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeZoneWithAbbreviation

private fun formatLocalDateWithPattern(
    year: Int,
    monthNumber: Int,
    day: Int,
    pattern: String,
): String {
    val calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
    val utc = NSTimeZone.timeZoneWithAbbreviation("UTC") ?: NSTimeZone.localTimeZone
    calendar.timeZone = utc

    val components = NSDateComponents().apply {
        this.year = year.toLong()
        this.month = monthNumber.toLong()
        this.day = day.toLong()
        this.hour = 12L
    }
    val nsDate = calendar.dateFromComponents(components) ?: return "$year-$monthNumber-$day"
    val formatter = NSDateFormatter().apply {
        this.calendar = calendar
        this.timeZone = utc
        this.locale = NSLocale.currentLocale
        this.dateFormat = pattern
    }
    return formatter.stringFromDate(nsDate)
}

actual fun formatDayLabel(date: LocalDate): String =
    formatLocalDateWithPattern(date.year, date.month.number, date.day, "MMM d, yyyy")

actual fun formatWeekRangeLabel(startDate: LocalDate, endDate: LocalDate): String {
    val start = formatLocalDateWithPattern(startDate.year, startDate.month.number, startDate.day, "MMM d")
    val end = formatLocalDateWithPattern(endDate.year, endDate.month.number, endDate.day, "MMM d, yyyy")
    return "$start - $end"
}

actual fun formatMonthYearLabel(year: Int, monthNumber: Int): String =
    formatLocalDateWithPattern(year, monthNumber, 1, "MMMM yyyy")

actual fun formatSessionTimestamp(epochMs: Long): String {
    val nsDate = NSDate.dateWithTimeIntervalSince1970(epochMs / 1000.0)
    val formatter = NSDateFormatter().apply {
        this.timeZone = NSTimeZone.localTimeZone
        this.locale = NSLocale.currentLocale
        this.dateFormat = "MMM d, yyyy  HH:mm"
    }
    return formatter.stringFromDate(nsDate)
}

actual fun shortWeekdayLabels(): List<String> {
    val formatter = NSDateFormatter().apply {
        this.locale = NSLocale.currentLocale
    }
    val symbols = formatter.shortWeekdaySymbols
        .filterIsInstance<String>()
    // NSDateFormatter shortWeekdaySymbols is 0-indexed starting Sunday (0=Sun, 1=Mon..6=Sat).
    val fallback = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    if (symbols.size < 7) return fallback
    return listOf(symbols[1], symbols[2], symbols[3], symbols[4], symbols[5], symbols[6], symbols[0])
}

actual fun narrowMonthLabels(): List<String> {
    val formatter = NSDateFormatter().apply {
        this.locale = NSLocale.currentLocale
    }
    val symbols = formatter.veryShortMonthSymbols
        .filterIsInstance<String>()
    val fallback = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
    return if (symbols.size >= 12) symbols.take(12) else fallback
}
