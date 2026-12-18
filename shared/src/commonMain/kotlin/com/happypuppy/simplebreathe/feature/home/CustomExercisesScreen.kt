package com.happypuppy.simplebreathe.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.core.ui.components.ExerciseCard
import com.happypuppy.simplebreathe.domain.model.Exercise
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.action_cancel
import com.happypuppy.simplebreathe.resources.action_create_pattern
import com.happypuppy.simplebreathe.resources.action_delete
import com.happypuppy.simplebreathe.resources.cd_delete_pattern
import com.happypuppy.simplebreathe.resources.cd_edit_pattern
import com.happypuppy.simplebreathe.resources.cd_move_down
import com.happypuppy.simplebreathe.resources.cd_move_up
import com.happypuppy.simplebreathe.resources.dialog_delete_pattern_body
import com.happypuppy.simplebreathe.resources.dialog_delete_pattern_title
import com.happypuppy.simplebreathe.resources.empty_custom_body
import com.happypuppy.simplebreathe.resources.empty_custom_title
import com.happypuppy.simplebreathe.resources.subtitle_create_pattern
import org.jetbrains.compose.resources.stringResource

@Composable
fun CustomExercisesScreen(
    viewModel: ExercisesViewModel,
    onStartExercise: (exerciseId: Long, cyclesOverride: Int) -> Unit,
    onCreatePattern: () -> Unit,
    onEditPattern: (exerciseId: Long) -> Unit,
    onOpenInfo: (exerciseId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val exercises by viewModel.customExercises.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<Exercise?>(null) }
    val fontScale = LocalDensity.current.fontScale
    val minCardWidth = if (fontScale >= 1.4f) 280.dp else 172.dp

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCardWidth),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "create_pattern_card", span = { GridItemSpan(maxLineSpan) }) {
            CreatePatternCard(onClick = onCreatePattern)
        }

        if (exercises.isEmpty()) {
            item(key = "empty_hint", span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.empty_custom_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(Res.string.empty_custom_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            itemsIndexed(exercises, key = { _, item -> item.id }) { index, exercise ->
                ExerciseCard(
                    exercise = exercise,
                    onClick = { onStartExercise(exercise.id, -1) },
                    onInfoClick = if (
                        exercise.description.isNotBlank() ||
                        exercise.benefits.isNotBlank() ||
                        exercise.method.isNotBlank()
                    ) {
                        { onOpenInfo(exercise.id) }
                    } else {
                        null
                    },
                    footerActions = {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row {
                                IconButton(
                                    onClick = { viewModel.moveCustomExercise(exercise.id, -1) },
                                    enabled = index > 0,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowUpward,
                                        contentDescription = stringResource(Res.string.cd_move_up),
                                        tint = Color.White.copy(alpha = if (index > 0) 0.92f else 0.35f),
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.moveCustomExercise(exercise.id, 1) },
                                    enabled = index < exercises.lastIndex,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDownward,
                                        contentDescription = stringResource(Res.string.cd_move_down),
                                        tint = Color.White.copy(
                                            alpha = if (index < exercises.lastIndex) 0.92f else 0.35f,
                                        ),
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { onEditPattern(exercise.id) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(Res.string.cd_edit_pattern),
                                        tint = Color.White.copy(alpha = 0.92f),
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDelete = exercise },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(Res.string.cd_delete_pattern),
                                        tint = Color.White.copy(alpha = 0.92f),
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(Res.string.dialog_delete_pattern_title)) },
            text = { Text(stringResource(Res.string.dialog_delete_pattern_body, target.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCustomExercise(target.id)
                        pendingDelete = null
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun CreatePatternCard(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.action_create_pattern),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(Res.string.subtitle_create_pattern),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
        }
    }
}
