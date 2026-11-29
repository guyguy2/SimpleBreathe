package com.happypuppy.simplebreathe.data.repository

import com.happypuppy.simplebreathe.data.local.dao.ExerciseDao
import com.happypuppy.simplebreathe.data.local.entity.toDomain
import com.happypuppy.simplebreathe.data.local.entity.toEntity
import com.happypuppy.simplebreathe.domain.model.Exercise
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExerciseRepository(
    private val exerciseDao: ExerciseDao,
) {
    fun observeDefaultExercises(): Flow<List<Exercise>> =
        exerciseDao.observeDefaultExercises().map { list -> list.map { it.toDomain() } }

    fun observeCustomExercises(): Flow<List<Exercise>> =
        exerciseDao.observeCustomExercises().map { list -> list.map { it.toDomain() } }

    fun observeById(id: Long): Flow<Exercise?> =
        exerciseDao.observeById(id).map { it?.toDomain() }

    suspend fun getById(id: Long): Exercise? =
        exerciseDao.getById(id)?.toDomain()

    suspend fun saveCustomExercise(exercise: Exercise): Long {
        require(exercise.name.isNotBlank()) { "Exercise name cannot be blank" }
        require(exercise.inhaleMs > 0L) { "Inhale duration must be greater than zero" }
        require(exercise.exhaleMs > 0L) { "Exhale duration must be greater than zero" }
        require(exercise.holdAfterInhaleMs >= 0L) { "Hold duration cannot be negative" }
        require(exercise.holdAfterExhaleMs >= 0L) { "Hold duration cannot be negative" }
        require(exercise.defaultCycles >= 1) { "Cycle count must be at least 1" }

        return if (exercise.id == 0L) {
            val nextOrder = exerciseDao.getMaxCustomSortOrder() + 1
            exerciseDao.insert(
                exercise.copy(
                    isDefault = false,
                    isBreathHoldTest = false,
                    sortOrder = nextOrder,
                ).toEntity(),
            )
        } else {
            exerciseDao.update(
                exercise.copy(
                    isDefault = false,
                    isBreathHoldTest = false,
                ).toEntity(),
            )
            exercise.id
        }
    }

    suspend fun updateExerciseSettings(exercise: Exercise) {
        exerciseDao.update(exercise.toEntity())
    }

    suspend fun reorderCustomExercises(orderedIds: List<Long>) {
        exerciseDao.updateSortOrders(orderedIds)
    }

    suspend fun deleteCustomExercise(id: Long) {
        exerciseDao.deleteCustomById(id)
    }
}
