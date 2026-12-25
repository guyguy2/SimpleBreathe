package com.happypuppy.simplebreathe.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplebreathe.core.haptics.HapticsController
import com.happypuppy.simplebreathe.data.backup.BackupErrorReason
import com.happypuppy.simplebreathe.data.backup.BackupOperations
import com.happypuppy.simplebreathe.data.backup.BackupValidationException
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesStore
import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SettingsStatus {
    EXPORT_SUCCESS,
    EXPORT_FAILED,
    IMPORT_READ_FAILED,
    RESTORE_SUCCESS,
    RESTORE_EMPTY_FILE,
    RESTORE_INVALID_JSON,
    RESTORE_UNSUPPORTED_VERSION,
    RESTORE_INVALID_DATA,
    RESTORE_FAILED,
    RESET_SUCCESS,
    RESET_FAILED,
}

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val hasVibrator: Boolean = true,
    val status: SettingsStatus? = null,
)

class SettingsViewModel(
    private val preferencesStore: UserPreferencesStore,
    private val backupOperations: BackupOperations,
    hapticsController: HapticsController,
) : ViewModel() {

    private val hasVibrator = hapticsController.hasVibrator
    private val status = MutableStateFlow<SettingsStatus?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesStore.preferences,
        status,
    ) { prefs, currentStatus ->
        SettingsUiState(
            preferences = prefs,
            hasVibrator = hasVibrator,
            status = currentStatus,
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

    suspend fun prepareExportJson(): Result<String> = try {
        Result.success(backupOperations.exportJson())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

    fun reportStatus(status: SettingsStatus) {
        this.status.value = status
    }

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            try {
                backupOperations.restoreJson(rawJson)
                status.value = SettingsStatus.RESTORE_SUCCESS
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupValidationException) {
                status.value = when (e.reason) {
                    BackupErrorReason.EMPTY_FILE -> SettingsStatus.RESTORE_EMPTY_FILE
                    BackupErrorReason.INVALID_JSON -> SettingsStatus.RESTORE_INVALID_JSON
                    BackupErrorReason.UNSUPPORTED_VERSION -> SettingsStatus.RESTORE_UNSUPPORTED_VERSION
                    BackupErrorReason.INVALID_DATA -> SettingsStatus.RESTORE_INVALID_DATA
                }
            } catch (_: Throwable) {
                status.value = SettingsStatus.RESTORE_FAILED
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            try {
                backupOperations.resetAllData()
                status.value = SettingsStatus.RESET_SUCCESS
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                status.value = SettingsStatus.RESET_FAILED
            }
        }
    }

    fun consumeStatus() {
        status.value = null
    }
}
