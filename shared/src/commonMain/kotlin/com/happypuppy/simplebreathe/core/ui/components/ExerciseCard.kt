package com.happypuppy.simplebreathe.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.happypuppy.simplebreathe.core.ui.theme.DurationFormatters
import com.happypuppy.simplebreathe.domain.model.Exercise
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.cd_exercise_info
import com.happypuppy.simplebreathe.resources.cd_exercise_options
import com.happypuppy.simplebreathe.resources.label_cycles_format
import com.happypuppy.simplebreathe.resources.label_prep_cycles_format
import org.jetbrains.compose.resources.stringResource

@Composable
fun ExerciseCard(
    exercise: Exercise,
    onClick: () -> Unit,
    onInfoClick: (() -> Unit)? = null,
    onOptionsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    footerActions: (@Composable () -> Unit)? = null,
) {
    val cardColor = Color(exercise.colorArgb)

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = cardColor,
            contentColor = Color.White,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = exercise.phaseBadgeText(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val fontScale = LocalDensity.current.fontScale
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                minLines = if (fontScale < 1.4f) 2 else 1,
                maxLines = if (fontScale >= 1.4f) 3 else 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (exercise.subtitle.isNotBlank()) {
                Text(
                    text = exercise.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = if (fontScale >= 1.4f) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            val metaLine = if (exercise.isBreathHoldTest) {
                stringResource(Res.string.label_prep_cycles_format, exercise.prepCycles)
            } else {
                val cyclesLabel = stringResource(Res.string.label_cycles_format, exercise.defaultCycles)
                val durationLabel = DurationFormatters.formatMinutesSeconds(exercise.totalDurationMs())
                "$cyclesLabel  \u00B7  $durationLabel"
            }
            Text(
                text = metaLine,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.9f),
            )

            if (onInfoClick != null || onOptionsClick != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onInfoClick != null) {
                        IconButton(
                            onClick = onInfoClick,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(Res.string.cd_exercise_info),
                                tint = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                    if (onOptionsClick != null) {
                        IconButton(
                            onClick = onOptionsClick,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = stringResource(Res.string.cd_exercise_options),
                                tint = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                }
            }

            if (footerActions != null) {
                footerActions()
            }
        }
    }
}
