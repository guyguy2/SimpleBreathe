package com.happypuppy.simplebreathe.feature.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.core.ui.theme.DurationFormatters
import com.happypuppy.simplebreathe.core.ui.theme.darkModeCardBorder
import com.happypuppy.simplebreathe.domain.model.ProgressPeriod
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.cd_next_range
import com.happypuppy.simplebreathe.resources.cd_previous_range
import com.happypuppy.simplebreathe.resources.chart_header_avg
import com.happypuppy.simplebreathe.resources.chart_header_total
import com.happypuppy.simplebreathe.resources.metric_average_hold
import com.happypuppy.simplebreathe.resources.metric_longest_hold
import com.happypuppy.simplebreathe.resources.metric_longest_streak
import com.happypuppy.simplebreathe.resources.metric_streak
import com.happypuppy.simplebreathe.resources.metric_streak_days
import com.happypuppy.simplebreathe.resources.metric_total_duration
import com.happypuppy.simplebreathe.resources.metric_total_sessions
import com.happypuppy.simplebreathe.resources.metric_total_tests
import com.happypuppy.simplebreathe.resources.period_day
import com.happypuppy.simplebreathe.resources.period_month
import com.happypuppy.simplebreathe.resources.period_week
import com.happypuppy.simplebreathe.resources.period_year
import com.happypuppy.simplebreathe.resources.tab_breathing_stats
import com.happypuppy.simplebreathe.resources.tab_hold_stats
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val fontScale = LocalDensity.current.fontScale
    val isLargeFont = fontScale >= 1.5f

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val kindOptions = listOf(
            SessionKind.BREATHING to stringResource(Res.string.tab_breathing_stats),
            SessionKind.BREATH_HOLD_TEST to stringResource(Res.string.tab_hold_stats),
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (isLargeFont || maxWidth < 320.dp) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = darkModeCardBorder(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup()
                            .padding(vertical = 4.dp),
                    ) {
                        kindOptions.forEach { (kind, label) ->
                            val selected = state.selectedKind == kind
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = { viewModel.selectKind(kind) },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = selected, onClick = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            } else {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    kindOptions.forEachIndexed { index, (kind, label) ->
                        SegmentedButton(
                            selected = state.selectedKind == kind,
                            onClick = { viewModel.selectKind(kind) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = kindOptions.size,
                            ),
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        }

        val metricTiles = if (state.selectedKind == SessionKind.BREATHING) {
            listOf(
                MetricTileItem(
                    label = stringResource(Res.string.metric_streak),
                    value = stringResource(Res.string.metric_streak_days, state.streakStats.currentStreak),
                    footnote = stringResource(Res.string.metric_longest_streak, state.streakStats.longestStreak),
                ),
                MetricTileItem(
                    label = stringResource(Res.string.metric_total_sessions),
                    value = state.breathingTotalSessions.toString(),
                ),
                MetricTileItem(
                    label = stringResource(Res.string.metric_total_duration),
                    value = DurationFormatters.formatCompactDuration(state.breathingTotalDurationSec),
                ),
            )
        } else {
            listOf(
                MetricTileItem(
                    label = stringResource(Res.string.metric_total_tests),
                    value = state.holdTotalTests.toString(),
                ),
                MetricTileItem(
                    label = stringResource(Res.string.metric_longest_hold),
                    value = DurationFormatters.formatHoldSeconds(state.holdLongestSec),
                ),
                MetricTileItem(
                    label = stringResource(Res.string.metric_average_hold),
                    value = DurationFormatters.formatHoldSeconds(state.holdAverageSec),
                ),
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (fontScale >= 1.3f || maxWidth < 380.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    metricTiles.forEach { item ->
                        MetricTile(
                            label = item.label,
                            value = item.value,
                            footnote = item.footnote,
                            allowWrap = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    metricTiles.forEach { item ->
                        MetricTile(
                            label = item.label,
                            value = item.value,
                            footnote = item.footnote,
                            allowWrap = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ProgressPeriod.entries.forEach { period ->
                val label = when (period) {
                    ProgressPeriod.DAY -> stringResource(Res.string.period_day)
                    ProgressPeriod.WEEK -> stringResource(Res.string.period_week)
                    ProgressPeriod.MONTH -> stringResource(Res.string.period_month)
                    ProgressPeriod.YEAR -> stringResource(Res.string.period_year)
                }
                FilterChip(
                    selected = state.selectedPeriod == period,
                    onClick = { viewModel.selectPeriod(period) },
                    label = { Text(text = label) },
                )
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
                            contentDescription = stringResource(Res.string.cd_previous_range),
                        )
                    }
                    Text(
                        text = state.periodSummary.rangeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        maxLines = if (isLargeFont) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { viewModel.shiftRange(1) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = stringResource(Res.string.cd_next_range),
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column {
                        Text(
                            text = stringResource(Res.string.chart_header_total),
                            style = MaterialTheme.typography.labelMedium,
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
                            text = stringResource(Res.string.chart_header_avg),
                            style = MaterialTheme.typography.labelMedium,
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

private data class MetricTileItem(
    val label: String,
    val value: String,
    val footnote: String? = null,
)

@Composable
private fun MetricTile(
    label: String,
    value: String,
    footnote: String? = null,
    allowWrap: Boolean = false,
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
                maxLines = if (allowWrap) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (allowWrap) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                BasicText(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = MaterialTheme.colorScheme.primary,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 14.sp,
                        maxFontSize = 20.sp,
                    ),
                )
            }
            if (!footnote.isNullOrBlank()) {
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (allowWrap) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
