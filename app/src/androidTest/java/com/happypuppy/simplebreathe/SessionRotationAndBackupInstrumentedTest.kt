package com.happypuppy.simplebreathe

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.simplebreathe.data.backup.BackupCodec
import com.happypuppy.simplebreathe.data.backup.BackupExerciseDto
import com.happypuppy.simplebreathe.data.backup.BackupManager
import com.happypuppy.simplebreathe.data.backup.BackupPayload
import com.happypuppy.simplebreathe.data.backup.BackupSessionRecordDto
import com.happypuppy.simplebreathe.data.local.BreatheDatabase
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesStore
import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionRotationAndBackupInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun f1_activeBreathingSessionSurvivesActivityRecreate() {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("Box Breathing").fetchSemanticsNodes().isNotEmpty()
        }

        rule.onAllNodesWithText("Box Breathing").onFirst().performClick()

        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("Pause").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Pause").assertIsDisplayed()

        // Recreate MainActivity (simulates rotation / configuration change).
        rule.activityRule.scenario.recreate()

        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("Pause").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Pause").assertIsDisplayed()
    }

    @Test
    fun f9_roomCustomOnlyBackupRestorePreservesAllDefaultsAndRemapsCustomCollisions() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BreatheDatabase::class.java,
        ).build()
        try {
            val prefsStore = InMemoryPrefsStore()
            val backupManager = BackupManager(db, prefsStore)

            val customOnlyPayload = BackupPayload(
                schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMs = 1_764_300_000_000L,
                preferences = UserPreferences(themeMode = ThemeMode.DARK),
                exercises = listOf(
                    BackupExerciseDto(
                        id = 1L,
                        name = "Colliding Custom Pattern",
                        isDefault = false,
                        inhaleMs = 4_000L,
                        exhaleMs = 6_000L,
                        defaultCycles = 5,
                        colorArgb = 0xFF3E7B8FL,
                    ),
                ),
                sessionRecords = listOf(
                    BackupSessionRecordDto(
                        id = 1L,
                        exerciseId = 1L,
                        exerciseName = "Colliding Custom Pattern",
                        kind = SessionKind.BREATHING,
                        durationSeconds = 50.0,
                        completedAtEpochMs = 1_764_290_000_000L,
                    ),
                ),
            )

            backupManager.restoreJson(BackupCodec.encode(customOnlyPayload))

            val allExercises = db.exerciseDao().getAllExercisesOnce()
            val defaults = allExercises.filter { it.isDefault }
            val customs = allExercises.filter { !it.isDefault }
            assertEquals("All 4 default exercises must survive custom-only restore", 4, defaults.size)
            assertEquals(1, customs.size)
            assertEquals("Colliding Custom Pattern", customs.single().name)
            assertTrue(
                "Remapped custom exercise ID must not collide with any default ID",
                customs.single().id !in defaults.map { it.id },
            )

            val records = db.sessionRecordDao().getAllOnce()
            assertEquals(1, records.size)
            assertEquals(
                "Session record exerciseId must remap to the new custom exercise ID",
                customs.single().id,
                records.single().exerciseId,
            )
        } finally {
            db.close()
        }
    }

    private class InMemoryPrefsStore : UserPreferencesStore {
        private val flow = MutableStateFlow(UserPreferences())
        override val preferences: Flow<UserPreferences> = flow
        override suspend fun getCurrent(): UserPreferences = flow.value
        override suspend fun setThemeMode(mode: ThemeMode) { flow.value = flow.value.copy(themeMode = mode) }
        override suspend fun setCueMode(mode: CueMode) { flow.value = flow.value.copy(cueMode = mode) }
        override suspend fun setNatureSoundId(soundId: String?) { flow.value = flow.value.copy(natureSoundId = soundId) }
        override suspend fun setNatureSoundGain(gain: Float) { flow.value = flow.value.copy(natureSoundGain = gain) }
        override suspend fun setVibrationEnabled(enabled: Boolean) { flow.value = flow.value.copy(vibrationEnabled = enabled) }
        override suspend fun setStartInstantly(enabled: Boolean) { flow.value = flow.value.copy(startInstantly = enabled) }
        override suspend fun setHideCountdown(hidden: Boolean) { flow.value = flow.value.copy(hideCountdown = hidden) }
        override suspend fun setHideTimer(hidden: Boolean) { flow.value = flow.value.copy(hideTimer = hidden) }
        override suspend fun setHideCycleIndicator(hidden: Boolean) { flow.value = flow.value.copy(hideCycleIndicator = hidden) }
        override suspend fun replaceAll(prefs: UserPreferences) { flow.value = prefs }
        override suspend fun resetToDefaults() { flow.value = UserPreferences() }
    }
}
