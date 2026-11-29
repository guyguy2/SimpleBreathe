package com.happypuppy.simplebreathe.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplebreathe.core.ui.theme.ExerciseColors
import com.happypuppy.simplebreathe.data.repository.ExerciseRepository
import com.happypuppy.simplebreathe.domain.model.Exercise
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PatternPreset(
    val label: String,
    val inhaleSec: Int,
    val holdInSec: Int,
    val exhaleSec: Int,
    val holdOutSec: Int,
    val cycles: Int,
)

data class CustomEditorUiState(
    val exerciseId: Long = 0L,
    val name: String = "",
    val nameError: Boolean = false,
    val inhaleSec: Int = 4,
    val holdInSec: Int = 0,
    val exhaleSec: Int = 4,
    val holdOutSec: Int = 0,
    val cycles: Int = 8,
    val colorArgb: Long = ExerciseColors.defaultArgb,
    val description: String = "",
    val benefits: String = "",
    val method: String = "",
    val sortOrder: Int = 0,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val hasLongHoldWarning: Boolean
        get() = holdInSec > 60 || holdOutSec > 60

    val totalDurationMs: Long
        get() = (inhaleSec + holdInSec + exhaleSec + holdOutSec) * 1000L * cycles
}

class CustomExerciseEditorViewModel(
    private val exerciseRepository: ExerciseRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomEditorUiState())
    val uiState: StateFlow<CustomEditorUiState> = _uiState.asStateFlow()

    private var loadedId: Long = -1L

    fun load(exerciseId: Long) {
        if (loadedId == exerciseId) return
        loadedId = exerciseId
        if (exerciseId == 0L) {
            _uiState.value = CustomEditorUiState()
            return
        }
        viewModelScope.launch {
            val existing = exerciseRepository.getById(exerciseId) ?: return@launch
            _uiState.value = CustomEditorUiState(
                exerciseId = existing.id,
                name = existing.name,
                inhaleSec = (existing.inhaleMs / 1000L).toInt().coerceIn(1, 120),
                holdInSec = (existing.holdAfterInhaleMs / 1000L).toInt().coerceIn(0, 120),
                exhaleSec = (existing.exhaleMs / 1000L).toInt().coerceIn(1, 120),
                holdOutSec = (existing.holdAfterExhaleMs / 1000L).toInt().coerceIn(0, 120),
                cycles = existing.defaultCycles.coerceIn(1, 60),
                colorArgb = existing.colorArgb,
                description = existing.description,
                benefits = existing.benefits,
                method = existing.method,
                sortOrder = existing.sortOrder,
            )
        }
    }

    fun setName(value: String) = _uiState.update { it.copy(name = value, nameError = false) }
    fun setInhaleSec(sec: Int) = _uiState.update { it.copy(inhaleSec = sec.coerceIn(1, 120)) }
    fun setHoldInSec(sec: Int) = _uiState.update { it.copy(holdInSec = sec.coerceIn(0, 120)) }
    fun setExhaleSec(sec: Int) = _uiState.update { it.copy(exhaleSec = sec.coerceIn(1, 120)) }
    fun setHoldOutSec(sec: Int) = _uiState.update { it.copy(holdOutSec = sec.coerceIn(0, 120)) }
    fun setCycles(cycles: Int) = _uiState.update { it.copy(cycles = cycles.coerceIn(1, 60)) }
    fun setColor(argb: Long) = _uiState.update { it.copy(colorArgb = argb) }
    fun setDescription(value: String) = _uiState.update { it.copy(description = value) }
    fun setBenefits(value: String) = _uiState.update { it.copy(benefits = value) }
    fun setMethod(value: String) = _uiState.update { it.copy(method = value) }

    fun applyPreset(preset: PatternPreset) {
        _uiState.update { state ->
            state.copy(
                name = state.name.ifBlank { preset.label },
                nameError = false,
                inhaleSec = preset.inhaleSec,
                holdInSec = preset.holdInSec,
                exhaleSec = preset.exhaleSec,
                holdOutSec = preset.holdOutSec,
                cycles = preset.cycles,
            )
        }
    }

    fun save() {
        val state = _uiState.value
        val trimmedName = state.name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(nameError = true) }
            return
        }
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            exerciseRepository.saveCustomExercise(
                Exercise(
                    id = state.exerciseId,
                    name = trimmedName,
                    isDefault = false,
                    isBreathHoldTest = false,
                    inhaleMs = state.inhaleSec * 1000L,
                    holdAfterInhaleMs = state.holdInSec * 1000L,
                    exhaleMs = state.exhaleSec * 1000L,
                    holdAfterExhaleMs = state.holdOutSec * 1000L,
                    defaultCycles = state.cycles,
                    colorArgb = state.colorArgb,
                    sortOrder = state.sortOrder,
                    description = state.description.trim(),
                    benefits = state.benefits.trim(),
                    method = state.method.trim(),
                ),
            )
            _uiState.update { it.copy(isSaving = false, saved = true) }
        }
    }

    companion object {
        val presets: List<PatternPreset> = listOf(
            PatternPreset("Coherent 5-5", 5, 0, 5, 0, 12),
            PatternPreset("Calming 4-6", 4, 0, 6, 0, 10),
            PatternPreset("Triangle 4-4-4", 4, 4, 4, 0, 8),
            PatternPreset("Energizing 6-2", 6, 0, 2, 0, 10),
            PatternPreset("Extended 4-2-6-2", 4, 2, 6, 2, 8),
        )
    }
}
