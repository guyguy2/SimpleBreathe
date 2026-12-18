package com.happypuppy.simplebreathe.feature.info

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.core.ui.theme.DurationFormatters
import com.happypuppy.simplebreathe.feature.home.ExercisesViewModel
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.action_start_session
import com.happypuppy.simplebreathe.resources.cd_back
import com.happypuppy.simplebreathe.resources.label_cycles_format
import com.happypuppy.simplebreathe.resources.label_prep_cycles_format
import com.happypuppy.simplebreathe.resources.section_about
import com.happypuppy.simplebreathe.resources.section_benefits
import com.happypuppy.simplebreathe.resources.section_method
import com.happypuppy.simplebreathe.resources.section_pattern
import com.happypuppy.simplebreathe.resources.title_exercise_info
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseInfoScreen(
    exerciseId: Long,
    viewModel: ExercisesViewModel,
    onBack: () -> Unit,
    onStartSession: (Long) -> Unit,
) {
    val exercise by viewModel.observeExercise(exerciseId)
        .collectAsStateWithLifecycle(initialValue = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(exercise?.name ?: stringResource(Res.string.title_exercise_info)) },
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
        val ex = exercise ?: return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = Color(ex.colorArgb),
                    contentColor = Color.White,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.section_pattern),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Text(
                        text = ex.phaseBadgeText(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    val summary = if (ex.isBreathHoldTest) {
                        stringResource(Res.string.label_prep_cycles_format, ex.prepCycles)
                    } else {
                        "${stringResource(Res.string.label_cycles_format, ex.defaultCycles)}  \u00B7  " +
                            DurationFormatters.formatMinutesSeconds(ex.totalDurationMs())
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }

            if (ex.description.isNotBlank()) {
                InfoCard(title = stringResource(Res.string.section_about), body = ex.description)
            }
            if (ex.benefits.isNotBlank()) {
                InfoCard(title = stringResource(Res.string.section_benefits), body = ex.benefits)
            }
            if (ex.method.isNotBlank()) {
                InfoCard(title = stringResource(Res.string.section_method), body = ex.method)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { onStartSession(ex.id) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                Text(
                    text = stringResource(Res.string.action_start_session),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
