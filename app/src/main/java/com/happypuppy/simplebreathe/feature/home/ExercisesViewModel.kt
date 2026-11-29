package com.happypuppy.simplebreathe.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplebreathe.data.repository.ExerciseRepository
import com.happypuppy.simplebreathe.domain.model.Exercise
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExercisesViewModel(
    private val exerciseRepository: ExerciseRepository,
) : ViewModel() {

    val defaultExercises: StateFlow<List<Exercise>> = exerciseRepository
        .observeDefaultExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val customExercises: StateFlow<List<Exercise>> = exerciseRepository
        .observeCustomExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeExercise(id: Long) = exerciseRepository.observeById(id)

    fun saveQuickSettings(
        exercise: Exercise,
        cycles: Int,
        prepCycles: Int,
        prepInhaleSec: Int,
        prepExhaleSec: Int,
    ) {
        viewModelScope.launch {
            val updated = if (exercise.isBreathHoldTest) {
                exercise.copy(
                    prepCycles = prepCycles.coerceIn(0, 5),
                    prepInhaleMs = prepInhaleSec.coerceIn(1, 15) * 1000L,
                    prepExhaleMs = prepExhaleSec.coerceIn(1, 15) * 1000L,
                )
            } else {
                exercise.copy(defaultCycles = cycles.coerceIn(1, 60))
            }
            exerciseRepository.updateExerciseSettings(updated)
        }
    }

    fun moveCustomExercise(exerciseId: Long, delta: Int) {
        val current = customExercises.value
        val index = current.indexOfFirst { it.id == exerciseId }
        if (index == -1) return
        val target = (index + delta).coerceIn(0, current.lastIndex)
        if (target == index) return

        val reordered = current.toMutableList()
        val moved = reordered.removeAt(index)
        reordered.add(target, moved)

        viewModelScope.launch {
            exerciseRepository.reorderCustomExercises(reordered.map { it.id })
        }
    }

    fun deleteCustomExercise(exerciseId: Long) {
        viewModelScope.launch {
            exerciseRepository.deleteCustomExercise(exerciseId)
        }
    }
}
