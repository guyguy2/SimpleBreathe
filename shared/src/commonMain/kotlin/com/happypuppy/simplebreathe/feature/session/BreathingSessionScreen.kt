package com.happypuppy.simplebreathe.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.core.platform.ForceLightSystemBarsEffect
import com.happypuppy.simplebreathe.core.platform.KeepScreenOnEffect
import com.happypuppy.simplebreathe.core.platform.PlatformBackHandler
import com.happypuppy.simplebreathe.core.platform.RequestNotificationPermissionEffect
import com.happypuppy.simplebreathe.core.ui.theme.DurationFormatters
import com.happypuppy.simplebreathe.core.ui.theme.ExerciseColors
import com.happypuppy.simplebreathe.domain.engine.BreathHoldPhase
import com.happypuppy.simplebreathe.domain.engine.SessionPhase
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.action_done
import com.happypuppy.simplebreathe.resources.action_pause
import com.happypuppy.simplebreathe.resources.action_repeat
import com.happypuppy.simplebreathe.resources.action_resume
import com.happypuppy.simplebreathe.resources.action_stop_and_save
import com.happypuppy.simplebreathe.resources.cd_ambient_sound
import com.happypuppy.simplebreathe.resources.cd_back
import com.happypuppy.simplebreathe.resources.cd_mute_audio
import com.happypuppy.simplebreathe.resources.cd_unmute_audio
import com.happypuppy.simplebreathe.resources.cue_deep_breath
import com.happypuppy.simplebreathe.resources.cue_exhale
import com.happypuppy.simplebreathe.resources.cue_focus
import com.happypuppy.simplebreathe.resources.cue_hold
import com.happypuppy.simplebreathe.resources.cue_holding
import com.happypuppy.simplebreathe.resources.cue_inhale
import com.happypuppy.simplebreathe.resources.cue_relax
import com.happypuppy.simplebreathe.resources.cue_well_done
import com.happypuppy.simplebreathe.resources.session_completed_summary
import com.happypuppy.simplebreathe.resources.session_cycle_progress
import com.happypuppy.simplebreathe.resources.session_hold_result
import com.happypuppy.simplebreathe.resources.session_paused
import com.happypuppy.simplebreathe.resources.session_prep_progress
import org.jetbrains.compose.resources.stringResource

@Composable
fun BreathingSessionScreen(
    exerciseId: Long,
    cyclesOverride: Int,
    viewModel: BreathingSessionViewModel,
    onExit: () -> Unit,
) {
    LaunchedEffect(exerciseId, cyclesOverride) {
        viewModel.startSession(exerciseId = exerciseId, cyclesOverride = cyclesOverride)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val progressState = viewModel.progressState.collectAsStateWithLifecycle()
    var showAmbientSheet by remember { mutableStateOf(false) }

    val handleExit = {
        viewModel.cancelAndCleanup()
        onExit()
    }

    PlatformBackHandler(onBack = handleExit)

    LaunchedEffect(state.isEndedByExternalStop) {
        if (state.isEndedByExternalStop) {
            onExit()
        }
    }

    KeepScreenOnEffect(enabled = state.isActiveForWakeLock)
    RequestNotificationPermissionEffect(shouldRequest = state.shouldRunPlaybackService)
    ForceLightSystemBarsEffect()

    BreathingSessionContent(
        state = state,
        phaseProgress = { progressState.value.phaseProgress },
        overallProgress = { progressState.value.overallProgress },
        onExit = handleExit,
        onToggleMute = viewModel::toggleMute,
        onOpenAmbientSheet = { showAmbientSheet = true },
        onTogglePause = viewModel::togglePause,
        onRepeatSession = viewModel::repeatSession,
        onStopAndSaveBreathHold = viewModel::stopAndSaveBreathHold,
    )

    if (showAmbientSheet) {
        AmbientSoundSheet(
            selectedTrackId = state.preferences.natureSoundId,
            volume = state.preferences.natureSoundGain,
            onSelectTrack = viewModel::selectAmbientTrack,
            onVolumeChange = viewModel::setAmbientVolume,
            onDismiss = { showAmbientSheet = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreathingSessionContent(
    state: SessionScreenUiState,
    phaseProgress: () -> Float,
    overallProgress: () -> Float,
    onExit: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenAmbientSheet: () -> Unit,
    onTogglePause: () -> Unit,
    onRepeatSession: () -> Unit,
    onStopAndSaveBreathHold: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val baseColor = Color(state.exercise?.colorArgb ?: ExerciseColors.defaultArgb)
    val backgroundBrush = remember(baseColor) {
        val darkerColor = Color(
            red = (baseColor.red * 0.65f).coerceIn(0f, 1f),
            green = (baseColor.green * 0.65f).coerceIn(0f, 1f),
            blue = (baseColor.blue * 0.65f).coerceIn(0f, 1f),
            alpha = 1f,
        )
        Brush.verticalGradient(listOf(baseColor, darkerColor))
    }

    val fontScale = LocalDensity.current.fontScale
    val isLargeFont = fontScale >= 1.5f

    val instructionText = if (state.isBreathHoldTest) {
        holdInstruction(state.holdState.phase)
    } else if (state.breathingState.isPaused) {
        stringResource(Res.string.session_paused)
    } else {
        breathingInstruction(state.breathingState.phase)
    }

    val motion = if (state.isBreathHoldTest) {
        when (state.holdState.phase) {
            BreathHoldPhase.PREP_INHALE, BreathHoldPhase.DEEP_BREATH -> VisualBreathMotion.EXPANDING
            BreathHoldPhase.PREP_EXHALE -> VisualBreathMotion.CONTRACTING
            BreathHoldPhase.HOLDING -> VisualBreathMotion.HOLD_FULL
            BreathHoldPhase.COMPLETED -> VisualBreathMotion.COMPLETED
            BreathHoldPhase.IDLE, BreathHoldPhase.RELAX -> VisualBreathMotion.REST
        }
    } else {
        when (state.breathingState.phase) {
            SessionPhase.INHALE -> VisualBreathMotion.EXPANDING
            SessionPhase.HOLD_IN -> VisualBreathMotion.HOLD_FULL
            SessionPhase.EXHALE -> VisualBreathMotion.CONTRACTING
            SessionPhase.HOLD_OUT -> VisualBreathMotion.HOLD_EMPTY
            SessionPhase.COMPLETED -> VisualBreathMotion.COMPLETED
            SessionPhase.IDLE, SessionPhase.RELAX, SessionPhase.FOCUS -> VisualBreathMotion.REST
        }
    }

    val primaryText = if (state.isBreathHoldTest) {
        val hold = state.holdState
        when (hold.phase) {
            BreathHoldPhase.HOLDING, BreathHoldPhase.COMPLETED ->
                DurationFormatters.formatStopwatch(hold.holdElapsedMs)
            BreathHoldPhase.IDLE -> ""
            else -> if (state.preferences.hideCountdown) {
                ""
            } else {
                hold.remainingPhaseSeconds.toString()
            }
        }
    } else {
        val br = state.breathingState
        when {
            br.phase == SessionPhase.COMPLETED -> ""
            br.phase == SessionPhase.IDLE -> ""
            state.preferences.hideCountdown -> ""
            else -> br.remainingPhaseSeconds.toString()
        }
    }

    val secondaryText = if (state.isBreathHoldTest) {
        val hold = state.holdState
        when {
            hold.phase == BreathHoldPhase.COMPLETED ->
                stringResource(
                    Res.string.session_hold_result,
                    DurationFormatters.formatHoldSeconds(hold.holdElapsedMs / 1000.0),
                )
            hold.phase == BreathHoldPhase.PREP_INHALE || hold.phase == BreathHoldPhase.PREP_EXHALE ->
                if (state.preferences.hideCycleIndicator || hold.totalPrepCycles == 0) {
                    null
                } else {
                    stringResource(
                        Res.string.session_prep_progress,
                        hold.currentPrepCycle,
                        hold.totalPrepCycles,
                    )
                }
            else -> null
        }
    } else {
        val br = state.breathingState
        when {
            br.phase == SessionPhase.COMPLETED ->
                stringResource(
                    Res.string.session_completed_summary,
                    DurationFormatters.formatCompactDuration(br.totalPlannedMs / 1000.0),
                )
            else -> null
        }
    }

    val accessibilityLabel = listOf(instructionText, primaryText)
        .filter { it.isNotBlank() }
        .joinToString(", ")

    val effectiveOverallProgress = if (state.isBreathHoldTest) phaseProgress else overallProgress

    val isCompleted = if (state.isBreathHoldTest) {
        state.holdState.phase == BreathHoldPhase.COMPLETED
    } else {
        state.breathingState.phase == SessionPhase.COMPLETED
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .safeDrawingPadding(),
    ) {
        val viewportHeight = maxHeight
        val isCompactLandscape = maxHeight < 480.dp && maxWidth > maxHeight

        if (isCompactLandscape) {
            val maxCanvasSize = (viewportHeight - 96.dp).coerceAtLeast(160.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SessionTopBar(
                    title = state.exercise?.name.orEmpty(),
                    isLargeFont = isLargeFont,
                    isMuted = state.isMuted,
                    hasAmbientSound = state.preferences.natureSoundId != null,
                    onExit = onExit,
                    onToggleMute = onToggleMute,
                    onOpenAmbientSheet = onOpenAmbientSheet,
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        BreathingCanvas(
                            motion = motion,
                            phaseProgress = phaseProgress,
                            overallProgress = effectiveOverallProgress,
                            centerPrimaryText = primaryText,
                            centerSecondaryText = secondaryText,
                            accessibilityLabel = accessibilityLabel,
                            modifier = Modifier.sizeIn(
                                maxWidth = maxCanvasSize,
                                maxHeight = maxCanvasSize,
                            ),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SessionInstructionText(text = instructionText)
                        SessionProgressMetaRow(state = state)
                        SessionActionControls(
                            state = state,
                            isCompleted = isCompleted,
                            isLargeFont = isLargeFont,
                            baseColor = baseColor,
                            compactBottomPadding = true,
                            onExit = onExit,
                            onRepeatSession = onRepeatSession,
                            onStopAndSaveBreathHold = onStopAndSaveBreathHold,
                            onTogglePause = onTogglePause,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                SessionTopBar(
                    title = state.exercise?.name.orEmpty(),
                    isLargeFont = isLargeFont,
                    isMuted = state.isMuted,
                    hasAmbientSound = state.preferences.natureSoundId != null,
                    onExit = onExit,
                    onToggleMute = onToggleMute,
                    onOpenAmbientSheet = onOpenAmbientSheet,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    SessionInstructionText(text = instructionText)

                    BreathingCanvas(
                        motion = motion,
                        phaseProgress = phaseProgress,
                        overallProgress = effectiveOverallProgress,
                        centerPrimaryText = primaryText,
                        centerSecondaryText = secondaryText,
                        accessibilityLabel = accessibilityLabel,
                    )

                    SessionProgressMetaRow(state = state)
                }

                SessionActionControls(
                    state = state,
                    isCompleted = isCompleted,
                    isLargeFont = isLargeFont,
                    baseColor = baseColor,
                    compactBottomPadding = false,
                    onExit = onExit,
                    onRepeatSession = onRepeatSession,
                    onStopAndSaveBreathHold = onStopAndSaveBreathHold,
                    onTogglePause = onTogglePause,
                )
            }
        }
    }
}

@Composable
private fun SessionTopBar(
    title: String,
    isLargeFont: Boolean,
    isMuted: Boolean,
    hasAmbientSound: Boolean,
    onExit: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenAmbientSheet: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onExit,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.cd_back),
                tint = Color.White,
            )
        }

        Text(
            text = title,
            style = if (isLargeFont) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.titleLarge
            },
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )

        IconButton(
            onClick = onToggleMute,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = if (isMuted) {
                    Icons.AutoMirrored.Outlined.VolumeOff
                } else {
                    Icons.AutoMirrored.Outlined.VolumeUp
                },
                contentDescription = stringResource(
                    if (isMuted) Res.string.cd_unmute_audio else Res.string.cd_mute_audio,
                ),
                tint = Color.White,
            )
        }

        IconButton(
            onClick = onOpenAmbientSheet,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.MusicNote,
                contentDescription = stringResource(Res.string.cd_ambient_sound),
                tint = if (hasAmbientSound) {
                    Color.White
                } else {
                    Color.White.copy(alpha = 0.7f)
                },
            )
        }
    }
}

@Composable
private fun SessionInstructionText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionProgressMetaRow(state: SessionScreenUiState) {
    if (!state.isBreathHoldTest && state.breathingState.phase != SessionPhase.IDLE) {
        val br = state.breathingState
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!state.preferences.hideCycleIndicator && br.currentCycle > 0) {
                Text(
                    text = stringResource(
                        Res.string.session_cycle_progress,
                        br.currentCycle,
                        br.totalCycles,
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                )
            }
            if (!state.preferences.hideTimer && br.totalPlannedMs > 0L) {
                Text(
                    text = "${DurationFormatters.formatMinutesSeconds(br.elapsedActiveMs)} / " +
                        DurationFormatters.formatMinutesSeconds(br.totalPlannedMs),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SessionActionControls(
    state: SessionScreenUiState,
    isCompleted: Boolean,
    isLargeFont: Boolean,
    baseColor: Color,
    compactBottomPadding: Boolean,
    onExit: () -> Unit,
    onRepeatSession: () -> Unit,
    onStopAndSaveBreathHold: () -> Unit,
    onTogglePause: () -> Unit,
) {
    val bottomPadding = if (compactBottomPadding) 4.dp else 16.dp

    when {
        isCompleted -> {
            if (isLargeFont) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .padding(bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onExit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = baseColor,
                        ),
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(Res.string.action_done))
                    }
                    OutlinedButton(
                        onClick = onRepeatSession,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    ) {
                        Icon(Icons.Outlined.Replay, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(Res.string.action_repeat))
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .padding(bottom = bottomPadding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onRepeatSession,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    ) {
                        Icon(Icons.Outlined.Replay, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(Res.string.action_repeat))
                    }
                    Button(
                        onClick = onExit,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = baseColor,
                        ),
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(Res.string.action_done))
                    }
                }
            }
        }

        state.isBreathHoldTest && state.holdState.phase == BreathHoldPhase.HOLDING -> {
            Button(
                onClick = onStopAndSaveBreathHold,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(bottom = bottomPadding),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = baseColor,
                ),
            ) {
                Icon(Icons.Outlined.Stop, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(Res.string.action_stop_and_save))
            }
        }

        !state.isBreathHoldTest && state.breathingState.isRunning -> {
            Button(
                onClick = onTogglePause,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(bottom = bottomPadding),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = baseColor,
                ),
            ) {
                Icon(
                    imageVector = if (state.breathingState.isPaused) {
                        Icons.Outlined.PlayArrow
                    } else {
                        Icons.Outlined.Pause
                    },
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    stringResource(
                        if (state.breathingState.isPaused) Res.string.action_resume else Res.string.action_pause,
                    ),
                )
            }
        }

        else -> {
            Spacer(modifier = Modifier.height(bottomPadding))
        }
    }
}

@Composable
private fun breathingInstruction(phase: SessionPhase): String = when (phase) {
    SessionPhase.RELAX -> stringResource(Res.string.cue_relax)
    SessionPhase.FOCUS -> stringResource(Res.string.cue_focus)
    SessionPhase.INHALE -> stringResource(Res.string.cue_inhale)
    SessionPhase.HOLD_IN, SessionPhase.HOLD_OUT -> stringResource(Res.string.cue_hold)
    SessionPhase.EXHALE -> stringResource(Res.string.cue_exhale)
    SessionPhase.COMPLETED -> stringResource(Res.string.cue_well_done)
    SessionPhase.IDLE -> ""
}

@Composable
private fun holdInstruction(phase: BreathHoldPhase): String = when (phase) {
    BreathHoldPhase.RELAX -> stringResource(Res.string.cue_relax)
    BreathHoldPhase.PREP_INHALE -> stringResource(Res.string.cue_inhale)
    BreathHoldPhase.PREP_EXHALE -> stringResource(Res.string.cue_exhale)
    BreathHoldPhase.DEEP_BREATH -> stringResource(Res.string.cue_deep_breath)
    BreathHoldPhase.HOLDING -> stringResource(Res.string.cue_holding)
    BreathHoldPhase.COMPLETED -> stringResource(Res.string.cue_well_done)
    BreathHoldPhase.IDLE -> ""
}
