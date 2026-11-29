package com.happypuppy.simplebreathe.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.happypuppy.simplebreathe.domain.model.Exercise

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
)

fun ExerciseEntity.toDomain(): Exercise = Exercise(
    id = id,
    stableKey = stableKey,
    name = name,
    subtitle = subtitle,
    isDefault = isDefault,
    isBreathHoldTest = isBreathHoldTest,
    inhaleMs = inhaleMs,
    holdAfterInhaleMs = holdAfterInhaleMs,
    exhaleMs = exhaleMs,
    holdAfterExhaleMs = holdAfterExhaleMs,
    defaultCycles = defaultCycles,
    colorArgb = colorArgb,
    sortOrder = sortOrder,
    description = description,
    benefits = benefits,
    method = method,
    prepCycles = prepCycles,
    prepInhaleMs = prepInhaleMs,
    prepExhaleMs = prepExhaleMs,
)

fun Exercise.toEntity(): ExerciseEntity = ExerciseEntity(
    id = id,
    stableKey = stableKey,
    name = name,
    subtitle = subtitle,
    isDefault = isDefault,
    isBreathHoldTest = isBreathHoldTest,
    inhaleMs = inhaleMs,
    holdAfterInhaleMs = holdAfterInhaleMs,
    exhaleMs = exhaleMs,
    holdAfterExhaleMs = holdAfterExhaleMs,
    defaultCycles = defaultCycles,
    colorArgb = colorArgb,
    sortOrder = sortOrder,
    description = description,
    benefits = benefits,
    method = method,
    prepCycles = prepCycles,
    prepInhaleMs = prepInhaleMs,
    prepExhaleMs = prepExhaleMs,
)
