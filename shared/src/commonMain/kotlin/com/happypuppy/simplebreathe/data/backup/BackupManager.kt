package com.happypuppy.simplebreathe.data.backup

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.happypuppy.simplebreathe.core.time.currentEpochMs
import com.happypuppy.simplebreathe.data.local.BreatheDatabase
import com.happypuppy.simplebreathe.data.local.DefaultExercisesSeed
import com.happypuppy.simplebreathe.data.local.entity.ExerciseEntity
import com.happypuppy.simplebreathe.data.local.entity.SessionRecordEntity
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesStore
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupExerciseDto(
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
)

@Serializable
data class BackupSessionRecordDto(
    val id: Long = 0L,
    val exerciseId: Long? = null,
    val exerciseName: String,
    val kind: SessionKind,
    val durationSeconds: Double,
    val completedAtEpochMs: Long,
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMs: Long,
    val preferences: UserPreferences,
    val exercises: List<BackupExerciseDto>,
    val sessionRecords: List<BackupSessionRecordDto>,
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: BackupPayload): String = json.encodeToString(payload)

    fun decodeAndValidate(rawJson: String): BackupPayload {
        if (rawJson.isBlank()) {
            throw IllegalArgumentException("Backup file is empty.")
        }
        val payload = try {
            json.decodeFromString<BackupPayload>(rawJson)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid backup JSON format.", e)
        }

        if (payload.schemaVersion != BackupPayload.CURRENT_SCHEMA_VERSION) {
            throw IllegalArgumentException(
                "Unsupported backup schema version: ${payload.schemaVersion}.",
            )
        }

        payload.exercises.forEach { ex ->
            if (ex.name.isBlank()) {
                throw IllegalArgumentException("Backup contains an exercise with a blank name.")
            }
            if (!ex.isBreathHoldTest && (ex.inhaleMs <= 0L || ex.exhaleMs <= 0L)) {
                throw IllegalArgumentException(
                    "Backup exercise '${ex.name}' has invalid inhale/exhale durations.",
                )
            }
            if (ex.holdAfterInhaleMs < 0L || ex.holdAfterExhaleMs < 0L || ex.defaultCycles < 1) {
                throw IllegalArgumentException(
                    "Backup exercise '${ex.name}' has invalid hold or cycle settings.",
                )
            }
        }

        payload.sessionRecords.forEach { record ->
            if (record.durationSeconds <= 0.0 || record.completedAtEpochMs <= 0L) {
                throw IllegalArgumentException("Backup contains an invalid session record.")
            }
        }

        return payload
    }
}

class BackupManager(
    private val database: BreatheDatabase,
    private val preferencesStore: UserPreferencesStore,
) {
    suspend fun exportJson(nowEpochMs: Long = currentEpochMs()): String {
        val prefs = preferencesStore.getCurrent()
        val exercises = database.exerciseDao().getAllExercisesOnce().map { it.toBackupDto() }
        val records = database.sessionRecordDao().getAllOnce().map { it.toBackupDto() }
        val payload = BackupPayload(
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = nowEpochMs,
            preferences = prefs,
            exercises = exercises,
            sessionRecords = records,
        )
        return BackupCodec.encode(payload)
    }

    suspend fun restoreJson(rawJson: String): BackupPayload {
        // Parse and validate completely before touching local persistence.
        val payload = BackupCodec.decodeAndValidate(rawJson)

        val exercisesToInsert = if (payload.exercises.any { it.isDefault }) {
            payload.exercises.map { it.toEntity() }
        } else {
            DefaultExercisesSeed.defaultEntities() + payload.exercises.map { it.toEntity() }
        }
        val recordsToInsert = payload.sessionRecords.map { it.toEntity() }

        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                database.sessionRecordDao().deleteAll()
                database.exerciseDao().deleteAll()
                database.exerciseDao().insertAll(exercisesToInsert)
                database.sessionRecordDao().insertAll(recordsToInsert)
            }
        }
        preferencesStore.replaceAll(payload.preferences)
        return payload
    }

    suspend fun resetAllData() {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                database.sessionRecordDao().deleteAll()
                database.exerciseDao().deleteAll()
                database.exerciseDao().insertAll(DefaultExercisesSeed.defaultEntities())
            }
        }
        preferencesStore.resetToDefaults()
    }
}

private fun ExerciseEntity.toBackupDto() = BackupExerciseDto(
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

private fun BackupExerciseDto.toEntity() = ExerciseEntity(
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

private fun SessionRecordEntity.toBackupDto() = BackupSessionRecordDto(
    id = id,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    kind = kind,
    durationSeconds = durationSeconds,
    completedAtEpochMs = completedAtEpochMs,
)

private fun BackupSessionRecordDto.toEntity() = SessionRecordEntity(
    id = id,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    kind = kind,
    durationSeconds = durationSeconds,
    completedAtEpochMs = completedAtEpochMs,
)
