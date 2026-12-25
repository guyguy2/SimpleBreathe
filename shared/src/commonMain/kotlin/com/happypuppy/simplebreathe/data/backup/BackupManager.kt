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

enum class BackupErrorReason {
    EMPTY_FILE,
    INVALID_JSON,
    UNSUPPORTED_VERSION,
    INVALID_DATA,
}

class BackupValidationException(
    val reason: BackupErrorReason,
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)

interface BackupOperations {
    suspend fun exportJson(nowEpochMs: Long = currentEpochMs()): String
    suspend fun restoreJson(rawJson: String): BackupPayload
    suspend fun resetAllData()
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
            throw BackupValidationException(
                reason = BackupErrorReason.EMPTY_FILE,
                message = "Backup file is empty.",
            )
        }
        val payload = try {
            json.decodeFromString<BackupPayload>(rawJson)
        } catch (e: Exception) {
            throw BackupValidationException(
                reason = BackupErrorReason.INVALID_JSON,
                message = "Invalid backup JSON format.",
                cause = e,
            )
        }

        if (payload.schemaVersion != BackupPayload.CURRENT_SCHEMA_VERSION) {
            throw BackupValidationException(
                reason = BackupErrorReason.UNSUPPORTED_VERSION,
                message = "Unsupported backup schema version: ${payload.schemaVersion}.",
            )
        }

        val seenIds = mutableSetOf<Long>()
        payload.exercises.forEach { ex ->
            if (ex.id < 0L) {
                throw BackupValidationException(
                    reason = BackupErrorReason.INVALID_DATA,
                    message = "Backup contains an exercise with a negative ID.",
                )
            }
            if (ex.id != 0L && !seenIds.add(ex.id)) {
                throw BackupValidationException(
                    reason = BackupErrorReason.INVALID_DATA,
                    message = "Backup contains duplicate exercise ID: ${ex.id}.",
                )
            }
            if (ex.name.isBlank()) {
                throw BackupValidationException(
                    reason = BackupErrorReason.INVALID_DATA,
                    message = "Backup contains an exercise with a blank name.",
                )
            }
            if (ex.isBreathHoldTest) {
                if (ex.prepCycles < 0 || ex.prepInhaleMs <= 0L || ex.prepExhaleMs <= 0L) {
                    throw BackupValidationException(
                        reason = BackupErrorReason.INVALID_DATA,
                        message = "Backup breath-hold exercise '${ex.name}' has invalid preparation settings.",
                    )
                }
            } else {
                if (ex.inhaleMs <= 0L || ex.exhaleMs <= 0L) {
                    throw BackupValidationException(
                        reason = BackupErrorReason.INVALID_DATA,
                        message = "Backup exercise '${ex.name}' has invalid inhale/exhale durations.",
                    )
                }
            }
            if (ex.holdAfterInhaleMs < 0L || ex.holdAfterExhaleMs < 0L || ex.defaultCycles < 1) {
                throw BackupValidationException(
                    reason = BackupErrorReason.INVALID_DATA,
                    message = "Backup exercise '${ex.name}' has invalid hold or cycle settings.",
                )
            }
        }

        payload.sessionRecords.forEach { record ->
            if (
                record.exerciseName.isBlank() ||
                !record.durationSeconds.isFinite() ||
                record.durationSeconds <= 0.0 ||
                record.completedAtEpochMs <= 0L
            ) {
                throw BackupValidationException(
                    reason = BackupErrorReason.INVALID_DATA,
                    message = "Backup contains an invalid session record.",
                )
            }
        }

        return payload
    }
}

internal fun remapNonDefaultRestore(
    defaultIds: Set<Long>,
    exercises: List<BackupExerciseDto>,
    records: List<BackupSessionRecordDto>,
): Pair<List<ExerciseEntity>, List<SessionRecordEntity>> {
    var nextId = maxOf(
        defaultIds.maxOrNull() ?: 0L,
        exercises.maxOfOrNull { it.id } ?: 0L,
    ) + 1L
    val idMap = mutableMapOf<Long, Long>()

    val remappedExercises = exercises.map { ex ->
        if (ex.id == 0L || ex.id in defaultIds) {
            val assignedId = nextId++
            if (ex.id != 0L) {
                idMap[ex.id] = assignedId
            }
            ex.toEntity().copy(id = assignedId)
        } else {
            ex.toEntity()
        }
    }

    val remappedRecords = records.map { record ->
        val mappedExerciseId = record.exerciseId?.let { idMap[it] ?: it }
        record.toEntity().copy(exerciseId = mappedExerciseId)
    }

    return remappedExercises to remappedRecords
}

class BackupManager(
    private val database: BreatheDatabase,
    private val preferencesStore: UserPreferencesStore,
) : BackupOperations {
    override suspend fun exportJson(nowEpochMs: Long): String {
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

    override suspend fun restoreJson(rawJson: String): BackupPayload {
        // Parse and validate completely before touching local persistence.
        val payload = BackupCodec.decodeAndValidate(rawJson)

        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                database.sessionRecordDao().deleteAll()
                database.exerciseDao().deleteAll()
                if (payload.exercises.any { it.isDefault }) {
                    database.exerciseDao().insertAll(payload.exercises.map { it.toEntity() })
                    database.sessionRecordDao().insertAll(payload.sessionRecords.map { it.toEntity() })
                } else {
                    val defaultIds = database.exerciseDao()
                        .insertAll(DefaultExercisesSeed.defaultEntities())
                        .toSet()
                    val (remappedExercises, remappedRecords) = remapNonDefaultRestore(
                        defaultIds = defaultIds,
                        exercises = payload.exercises,
                        records = payload.sessionRecords,
                    )
                    database.exerciseDao().insertAll(remappedExercises)
                    database.sessionRecordDao().insertAll(remappedRecords)
                }
            }
        }
        preferencesStore.replaceAll(payload.preferences)
        return payload
    }

    override suspend fun resetAllData() {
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
