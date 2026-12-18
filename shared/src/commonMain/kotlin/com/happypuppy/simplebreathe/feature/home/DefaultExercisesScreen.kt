package com.happypuppy.simplebreathe.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.core.ui.components.ExerciseCard
import com.happypuppy.simplebreathe.domain.model.Exercise

@Composable
fun DefaultExercisesScreen(
    viewModel: ExercisesViewModel,
    onStartExercise: (exerciseId: Long, cyclesOverride: Int) -> Unit,
    onOpenInfo: (exerciseId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val exercises by viewModel.defaultExercises.collectAsStateWithLifecycle()
    var sheetExercise by remember { mutableStateOf<Exercise?>(null) }
    val fontScale = LocalDensity.current.fontScale
    val minCardWidth = if (fontScale >= 1.4f) 280.dp else 164.dp

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCardWidth),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(exercises, key = { it.id }) { exercise ->
            ExerciseCard(
                exercise = exercise,
                onClick = { onStartExercise(exercise.id, -1) },
                onInfoClick = { onOpenInfo(exercise.id) },
                onOptionsClick = { sheetExercise = exercise },
            )
        }
    }

    sheetExercise?.let { selected ->
        ExerciseQuickSettingsSheet(
            exercise = selected,
            onDismiss = { sheetExercise = null },
            onSaveAndStart = { cycles, prepCycles, prepInhale, prepExhale ->
                viewModel.saveQuickSettings(selected, cycles, prepCycles, prepInhale, prepExhale)
                sheetExercise = null
                onStartExercise(selected.id, if (selected.isBreathHoldTest) -1 else cycles)
            },
            onSaveOnly = { cycles, prepCycles, prepInhale, prepExhale ->
                viewModel.saveQuickSettings(selected, cycles, prepCycles, prepInhale, prepExhale)
                sheetExercise = null
            },
            onOpenInfo = {
                val id = selected.id
                sheetExercise = null
                onOpenInfo(id)
            },
        )
    }
}
