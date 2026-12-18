package com.happypuppy.simplebreathe.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.SessionRecord

@Entity(
    tableName = "session_records",
    indices = [Index("completedAtEpochMs"), Index("kind")],
)
data class SessionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val exerciseId: Long? = null,
    val exerciseName: String,
    val kind: SessionKind,
    val durationSeconds: Double,
    val completedAtEpochMs: Long,
)

fun SessionRecordEntity.toDomain(): SessionRecord = SessionRecord(
    id = id,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    kind = kind,
    durationSeconds = durationSeconds,
    completedAtEpochMs = completedAtEpochMs,
)

fun SessionRecord.toEntity(): SessionRecordEntity = SessionRecordEntity(
    id = id,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    kind = kind,
    durationSeconds = durationSeconds,
    completedAtEpochMs = completedAtEpochMs,
)
