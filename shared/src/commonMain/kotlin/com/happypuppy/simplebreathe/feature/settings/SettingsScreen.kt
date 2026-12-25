package com.happypuppy.simplebreathe.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.core.audio.AudioCatalog
import com.happypuppy.simplebreathe.core.platform.AppVersionProvider
import com.happypuppy.simplebreathe.core.platform.PlatformInfo
import com.happypuppy.simplebreathe.core.platform.StoreReviewOpener
import com.happypuppy.simplebreathe.core.platform.rememberBackupFilePicker
import com.happypuppy.simplebreathe.core.ui.components.SettingsActionRow
import com.happypuppy.simplebreathe.core.ui.components.SettingsDivider
import com.happypuppy.simplebreathe.core.ui.components.SettingsSectionCard
import com.happypuppy.simplebreathe.core.ui.components.SettingsToggleRow
import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.feature.session.AmbientSoundSheet
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.about_version_format
import com.happypuppy.simplebreathe.resources.action_cancel
import com.happypuppy.simplebreathe.resources.action_reset
import com.happypuppy.simplebreathe.resources.action_restore
import com.happypuppy.simplebreathe.resources.ambient_off
import com.happypuppy.simplebreathe.resources.backup_export_success
import com.happypuppy.simplebreathe.resources.backup_reset_success
import com.happypuppy.simplebreathe.resources.backup_restore_success
import com.happypuppy.simplebreathe.resources.cd_back
import com.happypuppy.simplebreathe.resources.cue_mode_bell
import com.happypuppy.simplebreathe.resources.cue_mode_off
import com.happypuppy.simplebreathe.resources.cue_mode_voice
import com.happypuppy.simplebreathe.resources.dialog_reset_body
import com.happypuppy.simplebreathe.resources.dialog_reset_title
import com.happypuppy.simplebreathe.resources.dialog_restore_body
import com.happypuppy.simplebreathe.resources.dialog_restore_title
import com.happypuppy.simplebreathe.resources.error_backup_empty
import com.happypuppy.simplebreathe.resources.error_backup_export_failed
import com.happypuppy.simplebreathe.resources.error_backup_invalid_data
import com.happypuppy.simplebreathe.resources.error_backup_invalid_json
import com.happypuppy.simplebreathe.resources.error_backup_read_failed
import com.happypuppy.simplebreathe.resources.error_backup_reset_failed
import com.happypuppy.simplebreathe.resources.error_backup_restore_failed
import com.happypuppy.simplebreathe.resources.error_backup_unsupported_version
import com.happypuppy.simplebreathe.resources.error_open_store
import com.happypuppy.simplebreathe.resources.settings_about_row
import com.happypuppy.simplebreathe.resources.settings_export_backup
import com.happypuppy.simplebreathe.resources.settings_export_backup_desc
import com.happypuppy.simplebreathe.resources.settings_guided_cues
import com.happypuppy.simplebreathe.resources.settings_hide_countdown
import com.happypuppy.simplebreathe.resources.settings_hide_countdown_desc
import com.happypuppy.simplebreathe.resources.settings_hide_cycles
import com.happypuppy.simplebreathe.resources.settings_hide_cycles_desc
import com.happypuppy.simplebreathe.resources.settings_hide_timer
import com.happypuppy.simplebreathe.resources.settings_hide_timer_desc
import com.happypuppy.simplebreathe.resources.settings_import_backup
import com.happypuppy.simplebreathe.resources.settings_import_backup_desc
import com.happypuppy.simplebreathe.resources.settings_nature_sound
import com.happypuppy.simplebreathe.resources.settings_rate_app
import com.happypuppy.simplebreathe.resources.settings_rate_app_desc
import com.happypuppy.simplebreathe.resources.settings_rate_app_desc_ios
import com.happypuppy.simplebreathe.resources.settings_rate_app_ios
import com.happypuppy.simplebreathe.resources.settings_reset_all
import com.happypuppy.simplebreathe.resources.settings_reset_all_desc
import com.happypuppy.simplebreathe.resources.settings_section_about
import com.happypuppy.simplebreathe.resources.settings_section_appearance
import com.happypuppy.simplebreathe.resources.settings_section_data
import com.happypuppy.simplebreathe.resources.settings_section_exercise
import com.happypuppy.simplebreathe.resources.settings_section_sound
import com.happypuppy.simplebreathe.resources.settings_start_instantly
import com.happypuppy.simplebreathe.resources.settings_start_instantly_desc
import com.happypuppy.simplebreathe.resources.settings_vibration
import com.happypuppy.simplebreathe.resources.settings_vibration_unavailable
import com.happypuppy.simplebreathe.resources.theme_dark
import com.happypuppy.simplebreathe.resources.theme_light
import com.happypuppy.simplebreathe.resources.theme_system
import com.happypuppy.simplebreathe.resources.title_settings
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val appVersionProvider: AppVersionProvider = koinInject()
    val storeReviewOpener: StoreReviewOpener = koinInject()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val storeErrorMsg = stringResource(Res.string.error_open_store)

    var showAmbientSheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    val backupPicker = rememberBackupFilePicker(
        onExportResult = { result ->
            result.onSuccess {
                viewModel.reportStatus(SettingsStatus.EXPORT_SUCCESS)
            }.onFailure {
                viewModel.reportStatus(SettingsStatus.EXPORT_FAILED)
            }
        },
        onImportLoaded = { result ->
            result.onSuccess { rawJson ->
                pendingRestoreJson = rawJson
            }.onFailure {
                viewModel.reportStatus(SettingsStatus.IMPORT_READ_FAILED)
            }
        },
    )

    val resolvedStatusMessage = state.status?.let { status ->
        when (status) {
            SettingsStatus.EXPORT_SUCCESS -> stringResource(Res.string.backup_export_success)
            SettingsStatus.EXPORT_FAILED -> stringResource(Res.string.error_backup_export_failed)
            SettingsStatus.IMPORT_READ_FAILED -> stringResource(Res.string.error_backup_read_failed)
            SettingsStatus.RESTORE_SUCCESS -> stringResource(Res.string.backup_restore_success)
            SettingsStatus.RESTORE_EMPTY_FILE -> stringResource(Res.string.error_backup_empty)
            SettingsStatus.RESTORE_INVALID_JSON -> stringResource(Res.string.error_backup_invalid_json)
            SettingsStatus.RESTORE_UNSUPPORTED_VERSION -> stringResource(Res.string.error_backup_unsupported_version)
            SettingsStatus.RESTORE_INVALID_DATA -> stringResource(Res.string.error_backup_invalid_data)
            SettingsStatus.RESTORE_FAILED -> stringResource(Res.string.error_backup_restore_failed)
            SettingsStatus.RESET_SUCCESS -> stringResource(Res.string.backup_reset_success)
            SettingsStatus.RESET_FAILED -> stringResource(Res.string.error_backup_reset_failed)
        }
    }

    LaunchedEffect(state.status, resolvedStatusMessage) {
        val msg = resolvedStatusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeStatus()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.title_settings)) },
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SettingsSectionCard(title = stringResource(Res.string.settings_section_sound)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.settings_guided_cues),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CueMode.entries.forEach { mode ->
                            val label = when (mode) {
                                CueMode.OFF -> stringResource(Res.string.cue_mode_off)
                                CueMode.BELL -> stringResource(Res.string.cue_mode_bell)
                                CueMode.VOICE -> stringResource(Res.string.cue_mode_voice)
                            }
                            val icon = when (mode) {
                                CueMode.OFF -> Icons.AutoMirrored.Outlined.VolumeOff
                                CueMode.BELL -> Icons.Outlined.NotificationsActive
                                CueMode.VOICE -> Icons.Outlined.RecordVoiceOver
                            }
                            FilterChip(
                                selected = prefs.cueMode == mode,
                                onClick = { viewModel.setCueMode(mode) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text(text = label) },
                            )
                        }
                    }
                }
                SettingsDivider()

                val activeAmbientTrack = AudioCatalog.findAmbientTrack(prefs.natureSoundId)
                val activeAmbientLabel = activeAmbientTrack?.displayName
                    ?: stringResource(Res.string.ambient_off)
                val ambientEnabled = activeAmbientTrack != null
                SettingsActionRow(
                    title = stringResource(Res.string.settings_nature_sound),
                    subtitle = activeAmbientLabel,
                    icon = if (ambientEnabled) Icons.Outlined.MusicNote else Icons.Outlined.MusicOff,
                    iconTint = if (ambientEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    onClick = { showAmbientSheet = true },
                )
                SettingsDivider()

                val vibrationActive = prefs.vibrationEnabled && state.hasVibrator
                SettingsToggleRow(
                    title = stringResource(Res.string.settings_vibration),
                    subtitle = if (!state.hasVibrator) {
                        stringResource(Res.string.settings_vibration_unavailable)
                    } else {
                        null
                    },
                    checked = vibrationActive,
                    enabled = state.hasVibrator,
                    icon = Icons.Outlined.Vibration,
                    iconTint = if (vibrationActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    onCheckedChange = viewModel::setVibrationEnabled,
                )
            }

            SettingsSectionCard(title = stringResource(Res.string.settings_section_exercise)) {
                SettingsToggleRow(
                    title = stringResource(Res.string.settings_start_instantly),
                    subtitle = stringResource(Res.string.settings_start_instantly_desc),
                    checked = prefs.startInstantly,
                    icon = Icons.Outlined.Bolt,
                    onCheckedChange = viewModel::setStartInstantly,
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = stringResource(Res.string.settings_hide_countdown),
                    subtitle = stringResource(Res.string.settings_hide_countdown_desc),
                    checked = prefs.hideCountdown,
                    icon = Icons.Outlined.TimerOff,
                    onCheckedChange = viewModel::setHideCountdown,
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = stringResource(Res.string.settings_hide_timer),
                    subtitle = stringResource(Res.string.settings_hide_timer_desc),
                    checked = prefs.hideTimer,
                    icon = Icons.Outlined.VisibilityOff,
                    onCheckedChange = viewModel::setHideTimer,
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = stringResource(Res.string.settings_hide_cycles),
                    subtitle = stringResource(Res.string.settings_hide_cycles_desc),
                    checked = prefs.hideCycleIndicator,
                    icon = Icons.Outlined.Repeat,
                    onCheckedChange = viewModel::setHideCycleIndicator,
                )
            }

            SettingsSectionCard(title = stringResource(Res.string.settings_section_appearance)) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            ThemeMode.SYSTEM -> stringResource(Res.string.theme_system)
                            ThemeMode.LIGHT -> stringResource(Res.string.theme_light)
                            ThemeMode.DARK -> stringResource(Res.string.theme_dark)
                        }
                        val icon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                        }
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = { Text(text = label) },
                        )
                    }
                }
            }

            SettingsSectionCard(title = stringResource(Res.string.settings_section_data)) {
                SettingsActionRow(
                    title = stringResource(Res.string.settings_export_backup),
                    subtitle = stringResource(Res.string.settings_export_backup_desc),
                    icon = Icons.Outlined.FileDownload,
                    onClick = {
                        scope.launch {
                            viewModel.prepareExportJson()
                                .onSuccess { json ->
                                    backupPicker.launchExport("simple-breathe-backup.json", json)
                                }
                                .onFailure {
                                    viewModel.reportStatus(SettingsStatus.EXPORT_FAILED)
                                }
                        }
                    },
                )
                SettingsDivider()
                SettingsActionRow(
                    title = stringResource(Res.string.settings_import_backup),
                    subtitle = stringResource(Res.string.settings_import_backup_desc),
                    icon = Icons.Outlined.FileUpload,
                    onClick = { backupPicker.launchImport() },
                )
                SettingsDivider()
                SettingsActionRow(
                    title = stringResource(Res.string.settings_reset_all),
                    subtitle = stringResource(Res.string.settings_reset_all_desc),
                    isDestructive = true,
                    icon = Icons.Outlined.RestartAlt,
                    onClick = { showResetDialog = true },
                )
            }

            SettingsSectionCard(title = stringResource(Res.string.settings_section_about)) {
                SettingsActionRow(
                    title = stringResource(
                        if (PlatformInfo.isIos) Res.string.settings_rate_app_ios else Res.string.settings_rate_app,
                    ),
                    subtitle = stringResource(
                        if (PlatformInfo.isIos) Res.string.settings_rate_app_desc_ios else Res.string.settings_rate_app_desc,
                    ),
                    icon = Icons.Outlined.StarOutline,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        storeReviewOpener.openStoreReview {
                            scope.launch {
                                snackbarHostState.showSnackbar(storeErrorMsg)
                            }
                        }
                    },
                )
                SettingsDivider()
                SettingsActionRow(
                    title = stringResource(Res.string.settings_about_row),
                    subtitle = stringResource(Res.string.about_version_format, appVersionProvider.fullVersion),
                    icon = Icons.Outlined.Info,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    onClick = onOpenAbout,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAmbientSheet) {
        AmbientSoundSheet(
            selectedTrackId = prefs.natureSoundId,
            volume = prefs.natureSoundGain,
            onSelectTrack = viewModel::setNatureSoundId,
            onVolumeChange = viewModel::setNatureSoundGain,
            onDismiss = { showAmbientSheet = false },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(Res.string.dialog_reset_title)) },
            text = { Text(stringResource(Res.string.dialog_reset_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetAllData()
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.action_reset),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    pendingRestoreJson?.let { rawJson ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text(stringResource(Res.string.dialog_restore_title)) },
            text = { Text(stringResource(Res.string.dialog_restore_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreJson = null
                        viewModel.restoreBackupJson(rawJson)
                    },
                ) {
                    Text(stringResource(Res.string.action_restore))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}
