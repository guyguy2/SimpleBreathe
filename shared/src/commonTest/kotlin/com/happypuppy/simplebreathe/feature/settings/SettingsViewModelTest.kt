package com.happypuppy.simplebreathe.feature.settings

import app.cash.turbine.test
import com.happypuppy.simplebreathe.core.audio.CueType
import com.happypuppy.simplebreathe.core.haptics.HapticsController
import com.happypuppy.simplebreathe.data.backup.BackupErrorReason
import com.happypuppy.simplebreathe.data.backup.BackupOperations
import com.happypuppy.simplebreathe.data.backup.BackupPayload
import com.happypuppy.simplebreathe.data.backup.BackupValidationException
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesStore
import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private class FakeUserPreferencesStore(
    initial: UserPreferences = UserPreferences(),
) : UserPreferencesStore {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state

    override suspend fun getCurrent(): UserPreferences = state.value

    override suspend fun setThemeMode(mode: ThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun setCueMode(mode: CueMode) {
        state.value = state.value.copy(cueMode = mode)
    }

    override suspend fun setNatureSoundId(soundId: String?) {
        state.value = state.value.copy(natureSoundId = soundId)
    }

    override suspend fun setNatureSoundGain(gain: Float) {
        state.value = state.value.copy(natureSoundGain = gain)
    }

    override suspend fun setVibrationEnabled(enabled: Boolean) {
        state.value = state.value.copy(vibrationEnabled = enabled)
    }

    override suspend fun setStartInstantly(enabled: Boolean) {
        state.value = state.value.copy(startInstantly = enabled)
    }

    override suspend fun setHideCountdown(hidden: Boolean) {
        state.value = state.value.copy(hideCountdown = hidden)
    }

    override suspend fun setHideTimer(hidden: Boolean) {
        state.value = state.value.copy(hideTimer = hidden)
    }

    override suspend fun setHideCycleIndicator(hidden: Boolean) {
        state.value = state.value.copy(hideCycleIndicator = hidden)
    }

    override suspend fun replaceAll(prefs: UserPreferences) {
        state.value = prefs
    }

    override suspend fun resetToDefaults() {
        state.value = UserPreferences()
    }
}

private class FakeHapticsController(
    override val hasVibrator: Boolean = true,
) : HapticsController {
    override fun triggerForCue(cue: CueType, enabled: Boolean) = Unit
}

private class FakeBackupOperations(
    var onExport: suspend (Long) -> String = { "{}" },
    var onRestore: suspend (String) -> BackupPayload = {
        BackupPayload(
            exportedAtEpochMs = 1_764_300_000_000L,
            preferences = UserPreferences(),
            exercises = emptyList(),
            sessionRecords = emptyList(),
        )
    },
    var onReset: suspend () -> Unit = {},
) : BackupOperations {
    override suspend fun exportJson(nowEpochMs: Long): String = onExport(nowEpochMs)
    override suspend fun restoreJson(rawJson: String): BackupPayload = onRestore(rawJson)
    override suspend fun resetAllData() = onReset()
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private lateinit var testDispatcher: TestDispatcher

    @BeforeTest
    fun setUp() {
        testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun restoreBackupJsonMapsArbitraryRuntimeExceptionToGenericRestoreFailed() = runTest(testDispatcher) {
        val viewModel = SettingsViewModel(
            preferencesStore = FakeUserPreferencesStore(),
            backupOperations = FakeBackupOperations(
                onRestore = {
                    throw RuntimeException("SQLITE_CORRUPT: /data/user/0/secret.db")
                },
            ),
            hapticsController = FakeHapticsController(),
        )

        viewModel.uiState.test {
            assertNull(awaitItem().status)

            viewModel.restoreBackupJson("{}")
            assertEquals(SettingsStatus.RESTORE_FAILED, awaitItem().status)

            viewModel.consumeStatus()
            assertNull(awaitItem().status)
        }
        advanceUntilIdle()
    }

    @Test
    fun restoreBackupJsonMapsEachBackupValidationReasonToTypedStatus() = runTest(testDispatcher) {
        val backupOps = FakeBackupOperations()
        val viewModel = SettingsViewModel(
            preferencesStore = FakeUserPreferencesStore(),
            backupOperations = backupOps,
            hapticsController = FakeHapticsController(),
        )

        val expectedMappings = listOf(
            BackupErrorReason.EMPTY_FILE to SettingsStatus.RESTORE_EMPTY_FILE,
            BackupErrorReason.INVALID_JSON to SettingsStatus.RESTORE_INVALID_JSON,
            BackupErrorReason.UNSUPPORTED_VERSION to SettingsStatus.RESTORE_UNSUPPORTED_VERSION,
            BackupErrorReason.INVALID_DATA to SettingsStatus.RESTORE_INVALID_DATA,
        )

        viewModel.uiState.test {
            assertNull(awaitItem().status)

            expectedMappings.forEach { (reason, expectedStatus) ->
                backupOps.onRestore = {
                    throw BackupValidationException(reason, "internal failure for $reason")
                }
                viewModel.restoreBackupJson("payload")
                assertEquals(expectedStatus, awaitItem().status)

                viewModel.consumeStatus()
                assertNull(awaitItem().status)
            }
        }
        advanceUntilIdle()
    }

    @Test
    fun resetAllDataFailureMapsRawExceptionToGenericResetFailed() = runTest(testDispatcher) {
        val viewModel = SettingsViewModel(
            preferencesStore = FakeUserPreferencesStore(),
            backupOperations = FakeBackupOperations(
                onReset = {
                    throw IllegalStateException("I/O error writing /data/user/0/secret.db")
                },
            ),
            hapticsController = FakeHapticsController(),
        )

        viewModel.uiState.test {
            assertNull(awaitItem().status)

            viewModel.resetAllData()
            assertEquals(SettingsStatus.RESET_FAILED, awaitItem().status)

            viewModel.consumeStatus()
            assertNull(awaitItem().status)
        }
        advanceUntilIdle()
    }

    @Test
    fun restoreAndResetSuccessEmitExpectedStatuses() = runTest(testDispatcher) {
        val viewModel = SettingsViewModel(
            preferencesStore = FakeUserPreferencesStore(),
            backupOperations = FakeBackupOperations(),
            hapticsController = FakeHapticsController(),
        )

        viewModel.uiState.test {
            assertNull(awaitItem().status)

            viewModel.restoreBackupJson("{}")
            assertEquals(SettingsStatus.RESTORE_SUCCESS, awaitItem().status)

            viewModel.consumeStatus()
            assertNull(awaitItem().status)

            viewModel.resetAllData()
            assertEquals(SettingsStatus.RESET_SUCCESS, awaitItem().status)

            viewModel.consumeStatus()
            assertNull(awaitItem().status)
        }
        advanceUntilIdle()
    }
}
