package com.happypuppy.simplebreathe.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.happypuppy.simplebreathe.R
import com.happypuppy.simplebreathe.core.audio.AudioCatalog
import com.happypuppy.simplebreathe.core.ui.components.SettingsActionRow
import com.happypuppy.simplebreathe.core.ui.components.SettingsDivider
import com.happypuppy.simplebreathe.core.ui.components.SettingsSectionCard
import com.happypuppy.simplebreathe.core.ui.components.SettingsToggleRow
import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.feature.session.AmbientSoundSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val storeErrorMsg = stringResource(R.string.error_open_store)

    var showAmbientSheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportSuccessMsg = stringResource(R.string.backup_export_success)
    val restoreSuccessMsg = stringResource(R.string.backup_restore_success)
    val resetSuccessMsg = stringResource(R.string.backup_reset_success)

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(context, uri, exportSuccessMsg)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeStatusMessage()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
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
            // Sound & Vibration
            SettingsSectionCard(title = stringResource(R.string.settings_section_sound)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_guided_cues),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CueMode.entries.forEach { mode ->
                            val label = when (mode) {
                                CueMode.OFF -> stringResource(R.string.cue_mode_off)
                                CueMode.BELL -> stringResource(R.string.cue_mode_bell)
                                CueMode.VOICE -> stringResource(R.string.cue_mode_voice)
                            }
                            FilterChip(
                                selected = prefs.cueMode == mode,
                                onClick = { viewModel.setCueMode(mode) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
                SettingsDivider()

                val activeAmbientLabel = AudioCatalog.findAmbientTrack(prefs.natureSoundId)?.displayName
                    ?: stringResource(R.string.ambient_off)
                SettingsActionRow(
                    title = stringResource(R.string.settings_nature_sound),
                    subtitle = activeAmbientLabel,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    onClick = { showAmbientSheet = true },
                )
                SettingsDivider()

                SettingsToggleRow(
                    title = stringResource(R.string.settings_vibration),
                    subtitle = if (!state.hasVibrator) {
                        stringResource(R.string.settings_vibration_unavailable)
                    } else {
                        null
                    },
                    checked = prefs.vibrationEnabled && state.hasVibrator,
                    enabled = state.hasVibrator,
                    onCheckedChange = viewModel::setVibrationEnabled,
                )
            }

            // Session Display
            SettingsSectionCard(title = stringResource(R.string.settings_section_exercise)) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_start_instantly),
                    subtitle = stringResource(R.string.settings_start_instantly_desc),
                    checked = prefs.startInstantly,
                    onCheckedChange = viewModel::setStartInstantly,
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = stringResource(R.string.settings_hide_countdown),
                    subtitle = stringResource(R.string.settings_hide_countdown_desc),
                    checked = prefs.hideCountdown,
                    onCheckedChange = viewModel::setHideCountdown,
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = stringResource(R.string.settings_hide_timer),
                    subtitle = stringResource(R.string.settings_hide_timer_desc),
                    checked = prefs.hideTimer,
                    onCheckedChange = viewModel::setHideTimer,
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = stringResource(R.string.settings_hide_cycles),
                    subtitle = stringResource(R.string.settings_hide_cycles_desc),
                    checked = prefs.hideCycleIndicator,
                    onCheckedChange = viewModel::setHideCycleIndicator,
                )
            }

            // Appearance
            SettingsSectionCard(title = stringResource(R.string.settings_section_appearance)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                            ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                            ThemeMode.DARK -> stringResource(R.string.theme_dark)
                        }
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Data
            SettingsSectionCard(title = stringResource(R.string.settings_section_data)) {
                SettingsActionRow(
                    title = stringResource(R.string.settings_export_backup),
                    subtitle = stringResource(R.string.settings_export_backup_desc),
                    onClick = { exportLauncher.launch("simple-breathe-backup.json") },
                )
                SettingsDivider()
                SettingsActionRow(
                    title = stringResource(R.string.settings_import_backup),
                    subtitle = stringResource(R.string.settings_import_backup_desc),
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                )
                SettingsDivider()
                SettingsActionRow(
                    title = stringResource(R.string.settings_reset_all),
                    subtitle = stringResource(R.string.settings_reset_all_desc),
                    isDestructive = true,
                    onClick = { showResetDialog = true },
                )
            }

            // About
            SettingsSectionCard(title = stringResource(R.string.settings_section_about)) {
                SettingsActionRow(
                    title = stringResource(R.string.settings_rate_app),
                    subtitle = stringResource(R.string.settings_rate_app_desc),
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        openPlayStore(context) {
                            scope.launch {
                                snackbarHostState.showSnackbar(storeErrorMsg)
                            }
                        }
                    },
                )
                SettingsDivider()
                SettingsActionRow(
                    title = stringResource(R.string.settings_about_row),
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
            title = { Text(stringResource(R.string.dialog_reset_title)) },
            text = { Text(stringResource(R.string.dialog_reset_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetAllData(resetSuccessMsg)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_reset),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text(stringResource(R.string.dialog_restore_title)) },
            text = { Text(stringResource(R.string.dialog_restore_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        viewModel.importBackupFromUri(context, uri, restoreSuccessMsg)
                    },
                ) {
                    Text(stringResource(R.string.action_restore))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
