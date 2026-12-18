package com.happypuppy.simplebreathe.core.ui.theme

import kotlin.math.roundToLong

object DurationFormatters {

    fun formatMinutesSeconds(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }

    fun formatStopwatch(ms: Long): String {
        val safeMs = ms.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val tenths = (safeMs % 1000L) / 100L
        return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}.$tenths"
    }

    fun formatCompactDuration(seconds: Double): String {
        val totalSec = seconds.coerceAtLeast(0.0).roundToLong()
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val remSec = totalSec % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> if (remSec > 0L) "${minutes}m ${remSec}s" else "${minutes}m"
            else -> "${remSec}s"
        }
    }

    fun formatHoldSeconds(seconds: Double): String {
        val safe = seconds.coerceAtLeast(0.0)
        val totalTenths = (safe * 10.0).roundToLong()
        return if (totalTenths >= 600L) {
            val mins = totalTenths / 600L
            val remTenths = totalTenths % 600L
            val whole = remTenths / 10L
            val frac = remTenths % 10L
            "${mins}m $whole.${frac}s"
        } else {
            val whole = totalTenths / 10L
            val frac = totalTenths % 10L
            "$whole.${frac}s"
        }
    }
}
