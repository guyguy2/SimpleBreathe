package com.happypuppy.simplebreathe.data.backup

import com.happypuppy.simplebreathe.domain.model.CueMode
import com.happypuppy.simplebreathe.domain.model.SessionKind
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BackupManagerTest {

    @Test
    fun encodeAndDecodeRoundTripsValidPayload() {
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
    fun rejectsUnsupportedSchemaVersion() {
        val invalid = BackupCodec.encode(
            BackupPayload(
                schemaVersion = 99,
                exportedAtEpochMs = 1_764_300_000_000L,
                preferences = UserPreferences(),
                exercises = emptyList(),
                sessionRecords = emptyList(),
            ),
        )

        assertFailsWith<IllegalArgumentException> {
            BackupCodec.decodeAndValidate(invalid)
        }
    }

    @Test
    fun rejectsMalformedJsonAndBlankInput() {
        assertFailsWith<IllegalArgumentException> {
            BackupCodec.decodeAndValidate("")
        }
        assertFailsWith<IllegalArgumentException> {
            BackupCodec.decodeAndValidate("{ not valid json")
        }
    }

    @Test
    fun rejectsExerciseWithZeroInhaleDuration() {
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

        assertFailsWith<IllegalArgumentException> {
            BackupCodec.decodeAndValidate(invalid)
        }
    }

    @Test
    fun rejectsNegativeSessionDuration() {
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

        assertFailsWith<IllegalArgumentException> {
            BackupCodec.decodeAndValidate(invalid)
        }
    }

    @Test
    fun rejectsBreathHoldExerciseWithInvalidPrepSettings() {
        fun encodeBreathHold(
            prepCycles: Int = 2,
            prepInhaleMs: Long = 4_000L,
            prepExhaleMs: Long = 4_000L,
        ): String = BackupCodec.encode(
            BackupPayload(
                schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMs = 1_764_300_000_000L,
                preferences = UserPreferences(),
                exercises = listOf(
                    BackupExerciseDto(
                        id = 4L,
                        name = "Breath Hold Test",
                        isDefault = true,
                        isBreathHoldTest = true,
                        inhaleMs = 0L,
                        exhaleMs = 0L,
                        defaultCycles = 1,
                        colorArgb = 0xFF2C6450L,
                        prepCycles = prepCycles,
                        prepInhaleMs = prepInhaleMs,
                        prepExhaleMs = prepExhaleMs,
                    ),
                ),
                sessionRecords = emptyList(),
            ),
        )

        val negativePrepCycles = assertFailsWith<BackupValidationException> {
            BackupCodec.decodeAndValidate(encodeBreathHold(prepCycles = -1))
        }
        assertEquals(BackupErrorReason.INVALID_DATA, negativePrepCycles.reason)

        val zeroPrepInhale = assertFailsWith<BackupValidationException> {
            BackupCodec.decodeAndValidate(encodeBreathHold(prepInhaleMs = 0L))
        }
        assertEquals(BackupErrorReason.INVALID_DATA, zeroPrepInhale.reason)

        val zeroPrepExhale = assertFailsWith<BackupValidationException> {
            BackupCodec.decodeAndValidate(encodeBreathHold(prepExhaleMs = 0L))
        }
        assertEquals(BackupErrorReason.INVALID_DATA, zeroPrepExhale.reason)

        val validZeroPrep = BackupCodec.decodeAndValidate(encodeBreathHold(prepCycles = 0))
        assertEquals(1, validZeroPrep.exercises.size)
    }

    @Test
    fun rejectsBlankSessionRecordExerciseName() {
        val invalid = BackupCodec.encode(
            BackupPayload(
                schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMs = 1_764_300_000_000L,
                preferences = UserPreferences(),
                exercises = emptyList(),
                sessionRecords = listOf(
                    BackupSessionRecordDto(
                        exerciseName = "   ",
                        kind = SessionKind.BREATHING,
                        durationSeconds = 60.0,
                        completedAtEpochMs = 1_764_290_000_000L,
                    ),
                ),
            ),
        )

        val err = assertFailsWith<BackupValidationException> {
            BackupCodec.decodeAndValidate(invalid)
        }
        assertEquals(BackupErrorReason.INVALID_DATA, err.reason)
    }

    @Test
    fun rejectsDuplicateNonZeroExerciseIdsAndNegativeIds() {
        val duplicateIds = BackupCodec.encode(
            BackupPayload(
                schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMs = 1_764_300_000_000L,
                preferences = UserPreferences(),
                exercises = listOf(
                    BackupExerciseDto(
                        id = 7L,
                        name = "Custom A",
                        inhaleMs = 4_000L,
                        exhaleMs = 4_000L,
                        colorArgb = 0xFF1E5B63L,
                    ),
                    BackupExerciseDto(
                        id = 7L,
                        name = "Custom B",
                        inhaleMs = 5_000L,
                        exhaleMs = 5_000L,
                        colorArgb = 0xFF354F7AL,
                    ),
                ),
                sessionRecords = emptyList(),
            ),
        )

        val duplicateErr = assertFailsWith<BackupValidationException> {
            BackupCodec.decodeAndValidate(duplicateIds)
        }
        assertEquals(BackupErrorReason.INVALID_DATA, duplicateErr.reason)

        val negativeId = BackupCodec.encode(
            BackupPayload(
                schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMs = 1_764_300_000_000L,
                preferences = UserPreferences(),
                exercises = listOf(
                    BackupExerciseDto(
                        id = -1L,
                        name = "Negative",
                        inhaleMs = 4_000L,
                        exhaleMs = 4_000L,
                        colorArgb = 0xFF1E5B63L,
                    ),
                ),
                sessionRecords = emptyList(),
            ),
        )

        val negativeErr = assertFailsWith<BackupValidationException> {
            BackupCodec.decodeAndValidate(negativeId)
        }
        assertEquals(BackupErrorReason.INVALID_DATA, negativeErr.reason)
    }

    @Test
    fun remapNonDefaultRestorePreservesDefaultIdsOneToFourAndRemapsCollisions() {
        val defaultIds = setOf(1L, 2L, 3L, 4L)
        val exercises = listOf(
            BackupExerciseDto(
                id = 1L,
                name = "Colliding Custom",
                isDefault = false,
                inhaleMs = 4_000L,
                exhaleMs = 6_000L,
                colorArgb = 0xFF1E5B63L,
            ),
            BackupExerciseDto(
                id = 10L,
                name = "Safe Custom",
                isDefault = false,
                inhaleMs = 5_000L,
                exhaleMs = 5_000L,
                colorArgb = 0xFF354F7AL,
            ),
            BackupExerciseDto(
                id = 0L,
                name = "Zero Id Custom",
                isDefault = false,
                inhaleMs = 3_000L,
                exhaleMs = 3_000L,
                colorArgb = 0xFF5B4374L,
            ),
        )
        val records = listOf(
            BackupSessionRecordDto(
                id = 1L,
                exerciseId = 1L,
                exerciseName = "Colliding Custom",
                kind = SessionKind.BREATHING,
                durationSeconds = 90.0,
                completedAtEpochMs = 1_764_290_000_000L,
            ),
            BackupSessionRecordDto(
                id = 2L,
                exerciseId = 10L,
                exerciseName = "Safe Custom",
                kind = SessionKind.BREATHING,
                durationSeconds = 120.0,
                completedAtEpochMs = 1_764_291_000_000L,
            ),
            BackupSessionRecordDto(
                id = 3L,
                exerciseId = 99L,
                exerciseName = "Deleted Pattern",
                kind = SessionKind.BREATHING,
                durationSeconds = 60.0,
                completedAtEpochMs = 1_764_292_000_000L,
            ),
            BackupSessionRecordDto(
                id = 4L,
                exerciseId = null,
                exerciseName = "Unlinked",
                kind = SessionKind.BREATH_HOLD_TEST,
                durationSeconds = 45.0,
                completedAtEpochMs = 1_764_293_000_000L,
            ),
        )

        val (remappedExercises, remappedRecords) = remapNonDefaultRestore(
            defaultIds = defaultIds,
            exercises = exercises,
            records = records,
        )

        val assignedIds = remappedExercises.map { it.id }
        assertEquals(listOf(11L, 10L, 12L), assignedIds)
        assertTrue(assignedIds.none { it in defaultIds })
        assertEquals(listOf(11L, 10L, 99L, null), remappedRecords.map { it.exerciseId })
    }

    @Test
    fun remapNonDefaultRestorePreservesOffsetDefaultIdsAndRemapsCollisions() {
        val defaultIds = setOf(5L, 6L, 7L, 8L)
        val exercises = listOf(
            BackupExerciseDto(
                id = 1L,
                name = "Non Colliding Custom",
                isDefault = false,
                inhaleMs = 4_000L,
                exhaleMs = 4_000L,
                colorArgb = 0xFF1E5B63L,
            ),
            BackupExerciseDto(
                id = 5L,
                name = "Collides With Offset Default",
                isDefault = false,
                inhaleMs = 5_000L,
                exhaleMs = 5_000L,
                colorArgb = 0xFF354F7AL,
            ),
            BackupExerciseDto(
                id = 7L,
                name = "Collides With Another Default",
                isDefault = false,
                inhaleMs = 6_000L,
                exhaleMs = 6_000L,
                colorArgb = 0xFF5B4374L,
            ),
        )
        val records = listOf(
            BackupSessionRecordDto(
                id = 1L,
                exerciseId = 1L,
                exerciseName = "Non Colliding Custom",
                kind = SessionKind.BREATHING,
                durationSeconds = 80.0,
                completedAtEpochMs = 1_764_290_000_000L,
            ),
            BackupSessionRecordDto(
                id = 2L,
                exerciseId = 5L,
                exerciseName = "Collides With Offset Default",
                kind = SessionKind.BREATHING,
                durationSeconds = 100.0,
                completedAtEpochMs = 1_764_291_000_000L,
            ),
            BackupSessionRecordDto(
                id = 3L,
                exerciseId = 7L,
                exerciseName = "Collides With Another Default",
                kind = SessionKind.BREATHING,
                durationSeconds = 110.0,
                completedAtEpochMs = 1_764_292_000_000L,
            ),
            BackupSessionRecordDto(
                id = 4L,
                exerciseId = 42L,
                exerciseName = "Unrelated",
                kind = SessionKind.BREATHING,
                durationSeconds = 50.0,
                completedAtEpochMs = 1_764_293_000_000L,
            ),
        )

        val (remappedExercises, remappedRecords) = remapNonDefaultRestore(
            defaultIds = defaultIds,
            exercises = exercises,
            records = records,
        )

        val assignedIds = remappedExercises.map { it.id }
        assertEquals(listOf(1L, 9L, 10L), assignedIds)
        assertTrue(assignedIds.none { it in defaultIds })
        assertEquals(listOf(1L, 9L, 10L, 42L), remappedRecords.map { it.exerciseId })
    }
}
