package com.happypuppy.simplebreathe.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class SessionKind {
    BREATHING,
    BREATH_HOLD_TEST,
}

data class SessionRecord(
    val id: Long = 0L,
    val exerciseId: Long? = null,
    val exerciseName: String,
    val kind: SessionKind,
    val durationSeconds: Double,
    val completedAtEpochMs: Long,
)
