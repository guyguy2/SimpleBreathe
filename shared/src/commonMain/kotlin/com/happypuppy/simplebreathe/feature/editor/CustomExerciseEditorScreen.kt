package com.happypuppy.simplebreathe.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.core.ui.theme.DurationFormatters
import com.happypuppy.simplebreathe.core.ui.theme.ExerciseColors
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.action_save
import com.happypuppy.simplebreathe.resources.cd_back
import com.happypuppy.simplebreathe.resources.cd_decrease_seconds
import com.happypuppy.simplebreathe.resources.cd_increase_seconds
import com.happypuppy.simplebreathe.resources.error_pattern_name_required
import com.happypuppy.simplebreathe.resources.hint_pattern_name
import com.happypuppy.simplebreathe.resources.label_benefits
import com.happypuppy.simplebreathe.resources.label_description
import com.happypuppy.simplebreathe.resources.label_method
import com.happypuppy.simplebreathe.resources.label_pattern_name
import com.happypuppy.simplebreathe.resources.phase_exhale
import com.happypuppy.simplebreathe.resources.phase_hold_in
import com.happypuppy.simplebreathe.resources.phase_hold_out
import com.happypuppy.simplebreathe.resources.phase_inhale
import com.happypuppy.simplebreathe.resources.safety_long_hold_body
import com.happypuppy.simplebreathe.resources.safety_long_hold_title
import com.happypuppy.simplebreathe.resources.section_card_color
import com.happypuppy.simplebreathe.resources.section_cycles_duration
import com.happypuppy.simplebreathe.resources.section_optional_notes
import com.happypuppy.simplebreathe.resources.section_phases
import com.happypuppy.simplebreathe.resources.section_presets
import com.happypuppy.simplebreathe.resources.title_edit_pattern
import com.happypuppy.simplebreathe.resources.title_new_pattern
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseEditorScreen(
    exerciseId: Long,
    viewModel: CustomExerciseEditorViewModel,
    onBack: () -> Unit,
) {
    LaunchedEffect(exerciseId) {
        viewModel.load(exerciseId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var notesExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (exerciseId == 0L) Res.string.title_new_pattern else Res.string.title_edit_pattern,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.cd_back),
                        )
                    }
                },
                actions = {
                    val saveLabel = stringResource(Res.string.action_save)
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below,
                        ),
                        tooltip = { PlainTooltip { Text(saveLabel) } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(
                            onClick = viewModel::save,
                            enabled = !state.isSaving,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = saveLabel,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::setName,
                label = { Text(stringResource(Res.string.label_pattern_name)) },
                placeholder = { Text(stringResource(Res.string.hint_pattern_name)) },
                isError = state.nameError,
                supportingText = if (state.nameError) {
                    { Text(stringResource(Res.string.error_pattern_name_required)) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.section_presets),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp),
                ) {
                    items(CustomExerciseEditorViewModel.presets) { preset ->
                        AssistChip(
                            onClick = { viewModel.applyPreset(preset) },
                            label = { Text(preset.label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(Res.string.section_phases),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                PhaseStepperRow(
                    label = stringResource(Res.string.phase_inhale),
                    seconds = state.inhaleSec,
                    minSeconds = 1,
                    maxSeconds = 120,
                    onChange = viewModel::setInhaleSec,
                )
                PhaseStepperRow(
                    label = stringResource(Res.string.phase_hold_in),
                    seconds = state.holdInSec,
                    minSeconds = 0,
                    maxSeconds = 120,
                    onChange = viewModel::setHoldInSec,
                )
                PhaseStepperRow(
                    label = stringResource(Res.string.phase_exhale),
                    seconds = state.exhaleSec,
                    minSeconds = 1,
                    maxSeconds = 120,
                    onChange = viewModel::setExhaleSec,
                )
                PhaseStepperRow(
                    label = stringResource(Res.string.phase_hold_out),
                    seconds = state.holdOutSec,
                    minSeconds = 0,
                    maxSeconds = 120,
                    onChange = viewModel::setHoldOutSec,
                )
            }

            if (state.hasLongHoldWarning) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(Res.string.safety_long_hold_title),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = stringResource(Res.string.safety_long_hold_body),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.section_cycles_duration),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${state.cycles}  \u00B7  " +
                                DurationFormatters.formatMinutesSeconds(state.totalDurationMs),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Slider(
                        value = state.cycles.toFloat(),
                        onValueChange = { viewModel.setCycles(it.roundToInt()) },
                        valueRange = 1f..60f,
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(1, 4, 8, 12, 20).forEach { count ->
                            FilterChip(
                                selected = state.cycles == count,
                                onClick = { viewModel.setCycles(count) },
                                label = { Text(count.toString()) },
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(Res.string.section_card_color),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ExerciseColors.palette) { swatch ->
                        val selected = state.colorArgb == swatch.argb
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(swatch.color)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = CircleShape,
                                )
                                .clickable { viewModel.setColor(swatch.argb) }
                                .semantics { contentDescription = swatch.name },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { notesExpanded = !notesExpanded }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.section_optional_notes),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Icon(
                            imageVector = if (notesExpanded) {
                                Icons.Outlined.ExpandLess
                            } else {
                                Icons.Outlined.ExpandMore
                            },
                            contentDescription = null,
                        )
                    }
                    if (notesExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = state.description,
                                onValueChange = viewModel::setDescription,
                                label = { Text(stringResource(Res.string.label_description)) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                            )
                            OutlinedTextField(
                                value = state.benefits,
                                onValueChange = viewModel::setBenefits,
                                label = { Text(stringResource(Res.string.label_benefits)) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                            )
                            OutlinedTextField(
                                value = state.method,
                                onValueChange = viewModel::setMethod,
                                label = { Text(stringResource(Res.string.label_method)) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PhaseStepperRow(
    label: String,
    seconds: Int,
    minSeconds: Int,
    maxSeconds: Int,
    onChange: (Int) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = { if (seconds > minSeconds) onChange(seconds - 1) },
                        enabled = seconds > minSeconds,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Remove,
                            contentDescription = stringResource(Res.string.cd_decrease_seconds, label),
                        )
                    }
                    Text(
                        text = "${seconds}s",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FilledTonalIconButton(
                        onClick = { if (seconds < maxSeconds) onChange(seconds + 1) },
                        enabled = seconds < maxSeconds,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = stringResource(Res.string.cd_increase_seconds, label),
                        )
                    }
                }
            }
            Slider(
                value = seconds.toFloat(),
                onValueChange = { onChange(it.roundToInt()) },
                valueRange = minSeconds.toFloat()..maxSeconds.toFloat(),
            )
        }
    }
}
