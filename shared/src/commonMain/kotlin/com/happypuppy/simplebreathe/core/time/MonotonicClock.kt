package com.happypuppy.simplebreathe.core.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

interface MonotonicClock {
    fun elapsedRealtimeMs(): Long
}

expect class SystemMonotonicClock() : MonotonicClock

fun currentLocalDate(timeZone: TimeZone = TimeZone.currentSystemDefault()): LocalDate =
    Clock.System.now().toLocalDateTime(timeZone).date

fun currentEpochMs(): Long = Clock.System.now().toEpochMilliseconds()
