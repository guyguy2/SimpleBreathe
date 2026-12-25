package com.happypuppy.simplebreathe.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.happypuppy.simplebreathe.core.ui.theme.DurationFormatters
import com.happypuppy.simplebreathe.domain.model.Exercise
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.action_start_session
import com.happypuppy.simplebreathe.resources.action_view_info
import com.happypuppy.simplebreathe.resources.cd_decrease_cycles
import com.happypuppy.simplebreathe.resources.cd_decrease_prep_cycles
import com.happypuppy.simplebreathe.resources.cd_increase_cycles
import com.happypuppy.simplebreathe.resources.cd_increase_prep_cycles
import com.happypuppy.simplebreathe.resources.quick_settings_cycles
import com.happypuppy.simplebreathe.resources.quick_settings_prep_cycles
import com.happypuppy.simplebreathe.resources.quick_settings_prep_exhale
import com.happypuppy.simplebreathe.resources.quick_settings_prep_inhale
import com.happypuppy.simplebreathe.resources.quick_settings_total_duration
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseQuickSettingsSheet(
    exercise: Exercise,
    onDismiss: () -> Unit,
    onSaveAndStart: (cycles: Int, prepCycles: Int, prepInhaleSec: Int, prepExhaleSec: Int) -> Unit,
    onSaveOnly: (cycles: Int, prepCycles: Int, prepInhaleSec: Int, prepExhaleSec: Int) -> Unit,
    onOpenInfo: () -> Unit,
) {
    var cycles by remember(exercise.id) { mutableIntStateOf(exercise.defaultCycles.coerceIn(1, 60)) }
    var prepCycles by remember(exercise.id) { mutableIntStateOf(exercise.prepCycles.coerceIn(0, 5)) }
    var prepInhaleSec by remember(exercise.id) {
        mutableIntStateOf((exercise.prepInhaleMs / 1000L).toInt().coerceIn(2, 10))
    }
    var prepExhaleSec by remember(exercise.id) {
        mutableIntStateOf((exercise.prepExhaleMs / 1000L).toInt().coerceIn(2, 10))
    }

    val isLargeFont = LocalDensity.current.fontScale >= 1.5f

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.headlineSmall,
            )

            if (!exercise.isBreathHoldTest) {
                val totalMs = exercise.cycleDurationMs * cycles
                val cyclesHeader: @Composable (Modifier) -> Unit = { headerModifier ->
                    Column(modifier = headerModifier) {
                        Text(
                            text = stringResource(Res.string.quick_settings_cycles),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(
                                Res.string.quick_settings_total_duration,
                                DurationFormatters.formatMinutesSeconds(totalMs),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val cyclesStepper: @Composable () -> Unit = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = { if (cycles > 1) cycles -= 1 },
                            enabled = cycles > 1,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Remove,
                                contentDescription = stringResource(Res.string.cd_decrease_cycles),
                            )
                        }
                        Text(
                            text = cycles.toString(),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        FilledTonalIconButton(
                            onClick = { if (cycles < 60) cycles += 1 },
                            enabled = cycles < 60,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = stringResource(Res.string.cd_increase_cycles),
                            )
                        }
                    }
                }

                if (isLargeFont) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        cyclesHeader(Modifier.fillMaxWidth())
                        cyclesStepper()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        cyclesHeader(Modifier.weight(1f))
                        cyclesStepper()
                    }
                }

                Slider(
                    value = cycles.toFloat(),
                    onValueChange = { cycles = it.roundToInt().coerceIn(1, 60) },
                    valueRange = 1f..60f,
                )
            } else {
                val prepStepper: @Composable () -> Unit = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = { if (prepCycles > 0) prepCycles -= 1 },
                            enabled = prepCycles > 0,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Remove,
                                contentDescription = stringResource(Res.string.cd_decrease_prep_cycles),
                            )
                        }
                        Text(
                            text = prepCycles.toString(),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        FilledTonalIconButton(
                            onClick = { if (prepCycles < 5) prepCycles += 1 },
                            enabled = prepCycles < 5,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = stringResource(Res.string.cd_increase_prep_cycles),
                            )
                        }
                    }
                }

                if (isLargeFont) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.quick_settings_prep_cycles),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        prepStepper()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.quick_settings_prep_cycles),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        prepStepper()
                    }
                }

                Text(
                    text = stringResource(Res.string.quick_settings_prep_inhale, prepInhaleSec),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = prepInhaleSec.toFloat(),
                    onValueChange = { prepInhaleSec = it.roundToInt().coerceIn(2, 10) },
                    valueRange = 2f..10f,
                )

                Text(
                    text = stringResource(Res.string.quick_settings_prep_exhale, prepExhaleSec),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = prepExhaleSec.toFloat(),
                    onValueChange = { prepExhaleSec = it.roundToInt().coerceIn(2, 10) },
                    valueRange = 2f..10f,
                )
            }

            if (isLargeFont) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            onSaveAndStart(cycles, prepCycles, prepInhaleSec, prepExhaleSec)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(Res.string.action_start_session))
                    }

                    OutlinedButton(
                        onClick = {
                            onSaveOnly(cycles, prepCycles, prepInhaleSec, prepExhaleSec)
                            onOpenInfo()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(Res.string.action_view_info))
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onSaveOnly(cycles, prepCycles, prepInhaleSec, prepExhaleSec)
                            onOpenInfo()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(Res.string.action_view_info))
                    }

                    Button(
                        onClick = {
                            onSaveAndStart(cycles, prepCycles, prepInhaleSec, prepExhaleSec)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(Res.string.action_start_session))
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
