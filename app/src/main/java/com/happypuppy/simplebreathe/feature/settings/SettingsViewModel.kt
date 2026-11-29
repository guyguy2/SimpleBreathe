package com.happypuppy.simplebreathe.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplebreathe.core.haptics.HapticsController
import com.happypuppy.simplebreathe.data.backup.BackupManager
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesStore
import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val hasVibrator: Boolean = true,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val preferencesStore: UserPreferencesStore,
    private val backupManager: BackupManager,
    hapticsController: HapticsController,
) : ViewModel() {

    private val hasVibrator = hapticsController.hasVibrator
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesStore.preferences,
        statusMessage,
    ) { prefs, msg ->
        SettingsUiState(
            preferences = prefs,
            hasVibrator = hasVibrator,
            statusMessage = msg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(hasVibrator = hasVibrator),
    )

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        preferencesStore.setThemeMode(mode)
    }

    fun setCueMode(mode: CueMode) = viewModelScope.launch {
        preferencesStore.setCueMode(mode)
    }

    fun setNatureSoundId(trackId: String?) = viewModelScope.launch {
        preferencesStore.setNatureSoundId(trackId)
    }

    fun setNatureSoundGain(gain: Float) = viewModelScope.launch {
        preferencesStore.setNatureSoundGain(gain)
    }

    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesStore.setVibrationEnabled(enabled)
    }

    fun setStartInstantly(enabled: Boolean) = viewModelScope.launch {
        preferencesStore.setStartInstantly(enabled)
    }

    fun setHideCountdown(hidden: Boolean) = viewModelScope.launch {
        preferencesStore.setHideCountdown(hidden)
    }

    fun setHideTimer(hidden: Boolean) = viewModelScope.launch {
        preferencesStore.setHideTimer(hidden)
    }

    fun setHideCycleIndicator(hidden: Boolean) = viewModelScope.launch {
        preferencesStore.setHideCycleIndicator(hidden)
    }

    fun exportBackupToUri(context: Context, uri: Uri, successMessage: String) {
        viewModelScope.launch {
            runCatching {
                val json = backupManager.exportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output destination.")
                }
            }.onSuccess {
                statusMessage.value = successMessage
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Export failed."
            }
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri, successMessage: String) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    } ?: error("Unable to read selected file.")
                }
                backupManager.restoreJson(json)
            }.onSuccess {
                statusMessage.value = successMessage
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Restore failed."
            }
        }
    }

    fun resetAllData(successMessage: String) {
        viewModelScope.launch {
            runCatching {
                backupManager.resetAllData()
            }.onSuccess {
                statusMessage.value = successMessage
            }.onFailure { err ->
                statusMessage.value = err.message ?: "Reset failed."
            }
        }
    }

    fun consumeStatusMessage() {
        statusMessage.value = null
    }
}
