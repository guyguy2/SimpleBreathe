package com.happypuppy.simplebreathe.feature.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.happypuppy.simplebreathe.core.ui.theme.DurationFormatters
import com.happypuppy.simplebreathe.domain.model.ProgressBucket
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.chart_empty
import kotlin.math.max
import org.jetbrains.compose.resources.stringResource

@Composable
fun ProgressBarChart(
    buckets: List<ProgressBucket>,
    kind: SessionKind,
    modifier: Modifier = Modifier,
) {
    if (buckets.isEmpty()) return

    val values = remember(buckets, kind) {
        buckets.map { b ->
            if (kind == SessionKind.BREATH_HOLD_TEST) b.maxDurationSeconds else b.totalDurationSeconds
        }
    }
    val maxVal = remember(values) { values.maxOrNull() ?: 0.0 }
    var selectedIdx by remember(buckets, kind) { mutableIntStateOf(-1) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val selectedColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (maxVal <= 0.0) {
            Text(
                text = stringResource(Res.string.chart_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 32.dp),
            )
            return
        }

        if (selectedIdx in buckets.indices && values[selectedIdx] > 0.0) {
            val b = buckets[selectedIdx]
            val formatted = if (kind == SessionKind.BREATH_HOLD_TEST) {
                DurationFormatters.formatHoldSeconds(values[selectedIdx])
            } else {
                DurationFormatters.formatCompactDuration(values[selectedIdx])
            }
            Text(
                text = "${b.label}: $formatted (${b.sessionCount})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(buckets) {
                    detectTapGestures { offset ->
                        val step = size.width.toFloat() / max(1, buckets.size)
                        val idx = (offset.x / step).toInt().coerceIn(0, buckets.lastIndex)
                        selectedIdx = if (selectedIdx == idx) -1 else idx
                    }
                }
                .semantics {
                    contentDescription = "Session duration bar chart with ${buckets.size} intervals"
                },
        ) {
            val chartHeight = size.height
            val slotWidth = size.width / buckets.size.toFloat()
            val barWidth = (slotWidth * 0.58f).coerceIn(4.dp.toPx(), 28.dp.toPx())
            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                val y = chartHeight * (1f - fraction)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            values.forEachIndexed { idx, value ->
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, chartHeight - 3.dp.toPx()),
                    size = Size(barWidth, 3.dp.toPx()),
                    cornerRadius = corner,
                )
                if (value > 0.0) {
                    val ratio = (value / maxVal).toFloat().coerceIn(0.05f, 1f)
                    val barHeight = chartHeight * ratio
                    drawRoundRect(
                        color = if (idx == selectedIdx) selectedColor else primaryColor,
                        topLeft = Offset(left, chartHeight - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner,
                    )
                }
            }
        }

        val fontScale = LocalDensity.current.fontScale
        val stride = if (fontScale >= 1.5f) {
            when {
                buckets.size <= 7 -> 2
                buckets.size <= 12 -> 3
                buckets.size <= 24 -> 6
                else -> 8
            }
        } else {
            when {
                buckets.size <= 12 -> 1
                buckets.size <= 24 -> 4
                else -> 5
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            buckets.forEachIndexed { idx, bucket ->
                if (idx % stride == 0 || idx == buckets.lastIndex) {
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
