package com.happypuppy.simplebreathe.feature.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.core.time.formatSessionTimestamp
import com.happypuppy.simplebreathe.core.ui.theme.DurationFormatters
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.SessionRecord
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.action_cancel
import com.happypuppy.simplebreathe.resources.action_delete
import com.happypuppy.simplebreathe.resources.action_save
import com.happypuppy.simplebreathe.resources.cd_back
import com.happypuppy.simplebreathe.resources.cd_delete_pattern
import com.happypuppy.simplebreathe.resources.cd_edit_pattern
import com.happypuppy.simplebreathe.resources.dialog_delete_record_body
import com.happypuppy.simplebreathe.resources.dialog_delete_record_title
import com.happypuppy.simplebreathe.resources.dialog_edit_record_title
import com.happypuppy.simplebreathe.resources.history_empty
import com.happypuppy.simplebreathe.resources.title_edit_progress
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProgressScreen(
    viewModel: ProgressViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingRecord by remember { mutableStateOf<SessionRecord?>(null) }
    var durationInput by remember { mutableStateOf("") }
    var deletingRecord by remember { mutableStateOf<SessionRecord?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.title_edit_progress)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.cd_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (state.allRecords.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(Res.string.history_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.allRecords, key = { it.id }) { record ->
                    val timestamp = remember(record.completedAtEpochMs) {
                        formatSessionTimestamp(record.completedAtEpochMs)
                    }
                    val durationText = if (record.kind == SessionKind.BREATH_HOLD_TEST) {
                        DurationFormatters.formatHoldSeconds(record.durationSeconds)
                    } else {
                        DurationFormatters.formatCompactDuration(record.durationSeconds)
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = record.exerciseName,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "$timestamp  \u00B7  $durationText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingRecord = record
                                    durationInput = record.durationSeconds.toInt().coerceAtLeast(1).toString()
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(Res.string.cd_edit_pattern),
                                )
                            }
                            IconButton(
                                onClick = { deletingRecord = record },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(Res.string.cd_delete_pattern),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingRecord?.let { target ->
        AlertDialog(
            onDismissRequest = { editingRecord = null },
            title = { Text(stringResource(Res.string.dialog_edit_record_title)) },
            text = {
                OutlinedTextField(
                    value = durationInput,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' }) durationInput = input
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = durationInput.toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            viewModel.updateRecordDuration(target, parsed)
                        }
                        editingRecord = null
                    },
                ) {
                    Text(stringResource(Res.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRecord = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    deletingRecord?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingRecord = null },
            title = { Text(stringResource(Res.string.dialog_delete_record_title)) },
            text = { Text(stringResource(Res.string.dialog_delete_record_body, target.exerciseName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteRecord(target.id)
                        deletingRecord = null
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRecord = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}
