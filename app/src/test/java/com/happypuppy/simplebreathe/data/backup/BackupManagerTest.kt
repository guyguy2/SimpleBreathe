package com.happypuppy.simplebreathe.data.backup

import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupManagerTest {

    @Test
    fun `encode and decode round-trips valid payload`() {
        val original = BackupPayload(
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = 1_764_300_000_000L,
            preferences = UserPreferences(
                themeMode = ThemeMode.DARK,
                cueMode = CueMode.VOICE,
                natureSoundId = "soft_rain",
                natureSoundGain = 0.7f,
                vibrationEnabled = false,
                startInstantly = true,
                hideCountdown = true,
                hideTimer = false,
                hideCycleIndicator = true,
            ),
            exercises = listOf(
                BackupExerciseDto(
                    id = 10L,
                    name = "Coherent",
                    isDefault = false,
                    inhaleMs = 5_000L,
                    exhaleMs = 5_000L,
                    defaultCycles = 12,
                    colorArgb = 0xFF1E5B63L,
                ),
            ),
            sessionRecords = listOf(
                BackupSessionRecordDto(
                    id = 1L,
                    exerciseId = 10L,
                    exerciseName = "Coherent",
                    kind = SessionKind.BREATHING,
                    durationSeconds = 120.0,
                    completedAtEpochMs = 1_764_290_000_000L,
                ),
            ),
        )

        val json = BackupCodec.encode(original)
        val decoded = BackupCodec.decodeAndValidate(json)
        assertEquals(original, decoded)
    }

    @Test
    fun `rejects unsupported schema version`() {
        val invalid = BackupCodec.encode(
            BackupPayload(
                schemaVersion = 99,
                exportedAtEpochMs = 1_764_300_000_000L,
                preferences = UserPreferences(),
                exercises = emptyList(),
                sessionRecords = emptyList(),
            ),
        )

        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decodeAndValidate(invalid)
        }
    }

    @Test
    fun `rejects malformed json and blank input`() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decodeAndValidate("")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decodeAndValidate("{ not valid json")
        }
    }

    @Test
    fun `rejects exercise with zero inhale duration`() {
        val invalid = BackupCodec.encode(
            BackupPayload(
                schemaVersion = 1,
                exportedAtEpochMs = 1_764_300_000_000L,
                preferences = UserPreferences(),
                exercises = listOf(
                    BackupExerciseDto(
                        name = "Broken",
                        isBreathHoldTest = false,
                        inhaleMs = 0L,
                        exhaleMs = 4_000L,
                        defaultCycles = 4,
                        colorArgb = 0xFF1E5B63L,
                    ),
                ),
                sessionRecords = emptyList(),
            ),
        )

        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decodeAndValidate(invalid)
        }
    }

    @Test
    fun `rejects negative session duration`() {
        val invalid = BackupCodec.encode(
            BackupPayload(
                schemaVersion = 1,
                exportedAtEpochMs = 1_764_300_000_000L,
                preferences = UserPreferences(),
                exercises = emptyList(),
                sessionRecords = listOf(
                    BackupSessionRecordDto(
                        exerciseName = "Box",
                        kind = SessionKind.BREATHING,
                        durationSeconds = -10.0,
                        completedAtEpochMs = 1_764_290_000_000L,
                    ),
                ),
            ),
        )

        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decodeAndValidate(invalid)
        }
    }
}
