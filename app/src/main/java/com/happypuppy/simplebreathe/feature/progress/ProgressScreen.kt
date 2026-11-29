package com.happypuppy.simplebreathe.feature.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.R
import com.happypuppy.simplebreathe.core.ui.theme.DurationFormatters
import com.happypuppy.simplebreathe.domain.model.ProgressPeriod
import com.happypuppy.simplebreathe.domain.model.SessionKind

@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Segmented toggle: Breathing vs Breath Hold Test
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = state.selectedKind == SessionKind.BREATHING,
                onClick = { viewModel.selectKind(SessionKind.BREATHING) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                label = { Text(stringResource(R.string.tab_breathing_stats)) },
            )
            SegmentedButton(
                selected = state.selectedKind == SessionKind.BREATH_HOLD_TEST,
                onClick = { viewModel.selectKind(SessionKind.BREATH_HOLD_TEST) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                label = { Text(stringResource(R.string.tab_hold_stats)) },
            )
        }

        // All-time summary cards
        if (state.selectedKind == SessionKind.BREATHING) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = stringResource(R.string.metric_streak),
                    value = stringResource(R.string.metric_streak_days, state.streakStats.currentStreak),
                    footnote = stringResource(R.string.metric_longest_streak, state.streakStats.longestStreak),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = stringResource(R.string.metric_total_sessions),
                    value = state.breathingTotalSessions.toString(),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = stringResource(R.string.metric_total_duration),
                    value = DurationFormatters.formatCompactDuration(state.breathingTotalDurationSec),
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = stringResource(R.string.metric_total_tests),
                    value = state.holdTotalTests.toString(),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = stringResource(R.string.metric_longest_hold),
                    value = DurationFormatters.formatHoldSeconds(state.holdLongestSec),
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = stringResource(R.string.metric_average_hold),
                    value = DurationFormatters.formatHoldSeconds(state.holdAverageSec),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Period selector chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProgressPeriod.entries.forEach { period ->
                val label = when (period) {
                    ProgressPeriod.DAY -> stringResource(R.string.period_day)
                    ProgressPeriod.WEEK -> stringResource(R.string.period_week)
                    ProgressPeriod.MONTH -> stringResource(R.string.period_month)
                    ProgressPeriod.YEAR -> stringResource(R.string.period_year)
                }
                FilterChip(
                    selected = state.selectedPeriod == period,
                    onClick = { viewModel.selectPeriod(period) },
                    label = { Text(label) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Interactive bar chart card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { viewModel.shiftRange(-1) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_previous_range),
                        )
                    }
                    Text(
                        text = state.periodSummary.rangeLabel,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    IconButton(
                        onClick = { viewModel.shiftRange(1) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_range),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.chart_header_total),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (state.selectedKind == SessionKind.BREATH_HOLD_TEST) {
                                "${state.periodSummary.totalSessions}"
                            } else {
                                DurationFormatters.formatCompactDuration(state.periodSummary.totalDurationSeconds)
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.chart_header_avg),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (state.selectedKind == SessionKind.BREATH_HOLD_TEST) {
                                DurationFormatters.formatHoldSeconds(state.periodSummary.averageDurationSeconds)
                            } else {
                                DurationFormatters.formatCompactDuration(state.periodSummary.averageDurationSeconds)
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }

                ProgressBarChart(
                    buckets = state.periodSummary.buckets,
                    kind = state.selectedKind,
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    footnote: String? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (!footnote.isNullOrBlank()) {
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
