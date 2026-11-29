package com.happypuppy.simplebreathe.domain.model

data class Exercise(
    val id: Long = 0L,
    val stableKey: String? = null,
    val name: String,
    val subtitle: String = "",
    val isDefault: Boolean = false,
    val isBreathHoldTest: Boolean = false,
    val inhaleMs: Long,
    val holdAfterInhaleMs: Long = 0L,
    val exhaleMs: Long,
    val holdAfterExhaleMs: Long = 0L,
    val defaultCycles: Int = 8,
    val colorArgb: Long,
    val sortOrder: Int = 0,
    val description: String = "",
    val benefits: String = "",
    val method: String = "",
    val prepCycles: Int = 2,
    val prepInhaleMs: Long = 4_000L,
    val prepExhaleMs: Long = 4_000L,
) {
    val cycleDurationMs: Long
        get() = inhaleMs + holdAfterInhaleMs + exhaleMs + holdAfterExhaleMs

    fun totalDurationMs(cycles: Int = defaultCycles): Long =
        if (isBreathHoldTest) {
            prepCycles.coerceAtLeast(0) * (prepInhaleMs + prepExhaleMs)
        } else {
            cycleDurationMs * cycles.coerceAtLeast(1)
        }

    val hasLongHoldWarning: Boolean
        get() = holdAfterInhaleMs > LONG_HOLD_WARNING_THRESHOLD_MS ||
            holdAfterExhaleMs > LONG_HOLD_WARNING_THRESHOLD_MS

    fun phaseBadgeText(): String {
        if (isBreathHoldTest) return "Test"
        val inhaleS = (inhaleMs / 1000L).toInt()
        val holdInS = (holdAfterInhaleMs / 1000L).toInt()
        val exhaleS = (exhaleMs / 1000L).toInt()
        val holdOutS = (holdAfterExhaleMs / 1000L).toInt()
        return buildList {
            add("${inhaleS}s")
            if (holdInS > 0 || holdOutS > 0) add("${holdInS}s")
            add("${exhaleS}s")
            if (holdOutS > 0) add("${holdOutS}s")
        }.joinToString(" - ")
    }

    companion object {
        const val LONG_HOLD_WARNING_THRESHOLD_MS = 60_000L
    }
}
