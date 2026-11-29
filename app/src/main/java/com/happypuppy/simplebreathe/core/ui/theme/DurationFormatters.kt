package com.happypuppy.simplebreathe.core.ui.theme

import java.util.Locale
import kotlin.math.roundToLong

object DurationFormatters {

    fun formatMinutesSeconds(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }

    fun formatStopwatch(ms: Long): String {
        val safeMs = ms.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val tenths = (safeMs % 1000L) / 100L
        return String.format(Locale.getDefault(), "%02d:%02d.%d", minutes, seconds, tenths)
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
        return if (safe >= 60.0) {
            val mins = (safe / 60.0).toInt()
            val rem = safe - mins * 60.0
            String.format(Locale.getDefault(), "%dm %.1fs", mins, rem)
        } else {
            String.format(Locale.getDefault(), "%.1fs", safe)
        }
    }
}
