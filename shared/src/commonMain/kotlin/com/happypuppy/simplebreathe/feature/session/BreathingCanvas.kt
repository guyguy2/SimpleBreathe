package com.happypuppy.simplebreathe.feature.session

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happypuppy.simplebreathe.core.platform.rememberReducedMotionEnabled

enum class VisualBreathMotion {
    REST,
    EXPANDING,
    HOLD_FULL,
    CONTRACTING,
    HOLD_EMPTY,
    COMPLETED,
}

@Composable
fun BreathingCanvas(
    motion: VisualBreathMotion,
    phaseProgress: () -> Float,
    overallProgress: () -> Float,
    centerPrimaryText: String,
    centerSecondaryText: String?,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
    onPrimaryTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val density = LocalDensity.current
    val trackStroke = remember(density) {
        Stroke(width = with(density) { 6.dp.toPx() }, cap = StrokeCap.Round)
    }
    val checkStrokeWidth = remember(density) {
        with(density) { 7.dp.toPx() }
    }

    val checkAnim = remember { Animatable(0f) }
    LaunchedEffect(motion) {
        if (motion == VisualBreathMotion.COMPLETED) {
            checkAnim.snapTo(0f)
            checkAnim.animateTo(1f, animationSpec = tween(durationMillis = if (reducedMotion) 0 else 450))
        } else {
            checkAnim.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth(0.84f)
            .widthIn(max = 360.dp)
            .aspectRatio(1f)
            .clearAndSetSemantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val currentPhaseProgress = phaseProgress().coerceIn(0f, 1f)
            val currentOverallProgress = overallProgress().coerceIn(0f, 1f)
            val eased = FastOutSlowInEasing.transform(currentPhaseProgress)
            val targetScale = if (reducedMotion) {
                0.72f
            } else {
                when (motion) {
                    VisualBreathMotion.REST -> 0.52f
                    VisualBreathMotion.EXPANDING -> 0.38f + (0.90f - 0.38f) * eased
                    VisualBreathMotion.HOLD_FULL -> 0.90f
                    VisualBreathMotion.CONTRACTING -> 0.90f - (0.90f - 0.38f) * eased
                    VisualBreathMotion.HOLD_EMPTY -> 0.38f
                    VisualBreathMotion.COMPLETED -> 0.78f
                }
            }

            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = minDim * 0.44f

            val arcRadius = maxRadius + 10.dp.toPx()
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            drawArc(
                color = Color.White.copy(alpha = 0.20f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = trackStroke,
            )

            val sweepProgress = when (motion) {
                VisualBreathMotion.HOLD_FULL, VisualBreathMotion.HOLD_EMPTY -> currentPhaseProgress
                VisualBreathMotion.COMPLETED -> 1f
                else -> currentOverallProgress
            }
            if (sweepProgress > 0f) {
                drawArc(
                    color = Color.White.copy(alpha = 0.88f),
                    startAngle = -90f,
                    sweepAngle = 360f * sweepProgress,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = trackStroke,
                )
            }

            val activeRadius = maxRadius * targetScale
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = (activeRadius * 1.12f).coerceAtMost(maxRadius),
                center = center,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = activeRadius,
                center = center,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.30f),
                radius = activeRadius * 0.76f,
                center = center,
            )

            if (motion == VisualBreathMotion.COMPLETED && checkAnim.value > 0f) {
                val p = checkAnim.value
                val start = Offset(center.x - minDim * 0.10f, center.y - minDim * 0.10f)
                val mid = Offset(center.x - minDim * 0.02f, center.y - minDim * 0.02f)
                val end = Offset(center.x + minDim * 0.12f, center.y - minDim * 0.16f)

                val firstSeg = (p / 0.45f).coerceIn(0f, 1f)
                val p1 = Offset(
                    start.x + (mid.x - start.x) * firstSeg,
                    start.y + (mid.y - start.y) * firstSeg,
                )
                drawLine(
                    color = Color.White,
                    start = start,
                    end = p1,
                    strokeWidth = checkStrokeWidth,
                    cap = StrokeCap.Round,
                )
                if (p > 0.45f) {
                    val secondSeg = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    val p2 = Offset(
                        mid.x + (end.x - mid.x) * secondSeg,
                        mid.y + (end.y - mid.y) * secondSeg,
                    )
                    drawLine(
                        color = Color.White,
                        start = mid,
                        end = p2,
                        strokeWidth = checkStrokeWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        val fontScale = density.fontScale
        val primaryStyle = when {
            fontScale >= 1.5f && centerPrimaryText.length > 3 ->
                MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum")
            fontScale >= 1.5f ->
                MaterialTheme.typography.displaySmall
            else ->
                MaterialTheme.typography.displayLarge
        }
        val secondaryStyle = if (fontScale >= 1.5f) {
            MaterialTheme.typography.titleSmall
        } else {
            MaterialTheme.typography.titleMedium
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .padding(horizontal = 8.dp),
        ) {
            if (motion == VisualBreathMotion.COMPLETED) {
                Spacer(modifier = Modifier.height(34.dp))
            }
            if (centerPrimaryText.isNotBlank()) {
                BasicText(
                    text = centerPrimaryText,
                    style = primaryStyle.copy(
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    ),
                    onTextLayout = onPrimaryTextLayout,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 18.sp,
                        maxFontSize = primaryStyle.fontSize,
                    ),
                )
            }
            if (!centerSecondaryText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = centerSecondaryText,
                    style = secondaryStyle,
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
