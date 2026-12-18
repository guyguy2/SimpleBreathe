package com.happypuppy.simplebreathe.data.repository

import com.happypuppy.simplebreathe.core.time.currentEpochMs
import com.happypuppy.simplebreathe.data.local.dao.SessionRecordDao
import com.happypuppy.simplebreathe.data.local.entity.toDomain
import com.happypuppy.simplebreathe.data.local.entity.toEntity
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.SessionRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProgressRepository(
    private val sessionRecordDao: SessionRecordDao,
) {
    fun observeAllRecords(): Flow<List<SessionRecord>> =
        sessionRecordDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeRecordsByKind(kind: SessionKind): Flow<List<SessionRecord>> =
        sessionRecordDao.observeByKind(kind).map { list -> list.map { it.toDomain() } }

    suspend fun recordSession(
        exerciseId: Long?,
        exerciseName: String,
        kind: SessionKind,
        durationSeconds: Double,
        completedAtEpochMs: Long = currentEpochMs(),
    ): Long {
        require(durationSeconds > 0.0) { "Session duration must be positive" }
        return sessionRecordDao.insert(
            SessionRecord(
                exerciseId = exerciseId,
                exerciseName = exerciseName,
                kind = kind,
                durationSeconds = durationSeconds,
                completedAtEpochMs = completedAtEpochMs,
            ).toEntity(),
        )
    }

    suspend fun updateRecord(record: SessionRecord) {
        require(record.durationSeconds > 0.0) { "Session duration must be positive" }
        sessionRecordDao.update(record.toEntity())
    }

    suspend fun deleteRecord(id: Long) {
        sessionRecordDao.deleteById(id)
    }

    suspend fun clearAllRecords() {
        sessionRecordDao.deleteAll()
    }
}
