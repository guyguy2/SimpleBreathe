package com.happypuppy.simplebreathe.core.audio

import android.media.AudioManager
import com.happypuppy.simplebreathe.R
import com.happypuppy.simplebreathe.domain.engine.BreathHoldPhase
import com.happypuppy.simplebreathe.domain.engine.SessionPhase
import com.happypuppy.simplebreathe.feature.session.toCueType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioCatalogAndFocusTest {

    @Test
    fun `ambient catalog contains four unique tracks and resolves by id`() {
        val ids = AudioCatalog.ambientTracks.map { it.id }
        assertEquals(4, ids.size)
        assertEquals(4, ids.distinct().size)

        assertNotNull(AudioCatalog.findAmbientTrack(AudioCatalog.TRACK_SOFT_RAIN))
        assertNotNull(AudioCatalog.findAmbientTrack(AudioCatalog.TRACK_OCEAN_WAVES))
        assertNotNull(AudioCatalog.findAmbientTrack(AudioCatalog.TRACK_FOREST_WIND))
        assertNotNull(AudioCatalog.findAmbientTrack(AudioCatalog.TRACK_WARM_DRONE))
        assertNull(AudioCatalog.findAmbientTrack(null))
        assertNull(AudioCatalog.findAmbientTrack("unknown_track"))
    }

    @Test
    fun `audio focus policy maps Android focus states cleanly`() {
        assertEquals(
            AudioFocusAction.PAUSE_SESSION,
            AudioFocusPolicy.mapFocusChange(AudioManager.AUDIOFOCUS_LOSS),
        )
        assertEquals(
            AudioFocusAction.PAUSE_SESSION,
            AudioFocusPolicy.mapFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT),
        )
        assertEquals(
            AudioFocusAction.DUCK_AMBIENT,
            AudioFocusPolicy.mapFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK),
        )
        assertEquals(
            AudioFocusAction.RESTORE_VOLUME,
            AudioFocusPolicy.mapFocusChange(AudioManager.AUDIOFOCUS_GAIN),
        )
    }

    @Test
    fun `cue types have non-blank speech text and only COMPLETED is marked completion`() {
        CueType.entries.forEach { cue ->
            assertTrue(cue.speechText.isNotBlank())
        }
        assertEquals(listOf(CueType.COMPLETED), CueType.entries.filter { it.isCompletion })
    }

    @Test
    fun `inhale and exhale cues resolve to distinct bell sounds and raw resources`() {
        val inhaleBell = AudioCatalog.bellSoundFor(CueType.INHALE)
        val exhaleBell = AudioCatalog.bellSoundFor(CueType.EXHALE)

        assertEquals(BellSound.INHALE, inhaleBell)
        assertEquals(BellSound.EXHALE, exhaleBell)
        assertNotEquals(inhaleBell, exhaleBell)
        assertNotEquals(inhaleBell.rawResId, exhaleBell.rawResId)
    }

    @Test
    fun `hold, intro, and completion cues map cleanly and all bell sounds have unique resources`() {
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(CueType.HOLD))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(CueType.RELAX))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(CueType.FOCUS))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(CueType.DEEP_BREATH))
        assertEquals(BellSound.COMPLETION, AudioCatalog.bellSoundFor(CueType.COMPLETED))

        assertEquals(R.raw.cue_inhale, BellSound.INHALE.rawResId)
        assertEquals(R.raw.cue_exhale, BellSound.EXHALE.rawResId)
        assertEquals(R.raw.cue_bell, BellSound.NEUTRAL.rawResId)
        assertEquals(R.raw.cue_end_bell, BellSound.COMPLETION.rawResId)

        CueType.entries.forEach { cue ->
            assertTrue(AudioCatalog.bellSoundFor(cue).rawResId != 0)
        }
        val rawIds = BellSound.entries.map { it.rawResId }
        assertEquals(rawIds.size, rawIds.distinct().size)
    }

    @Test
    fun `breathing and breath hold phases map inhale, exhale, prep, hold, and completion to expected bell sounds`() {
        assertEquals(BellSound.INHALE, AudioCatalog.bellSoundFor(SessionPhase.INHALE.toCueType()!!))
        assertEquals(BellSound.EXHALE, AudioCatalog.bellSoundFor(SessionPhase.EXHALE.toCueType()!!))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(SessionPhase.HOLD_IN.toCueType()!!))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(SessionPhase.HOLD_OUT.toCueType()!!))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(SessionPhase.RELAX.toCueType()!!))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(SessionPhase.FOCUS.toCueType()!!))
        assertEquals(BellSound.COMPLETION, AudioCatalog.bellSoundFor(SessionPhase.COMPLETED.toCueType()!!))
        assertNull(SessionPhase.IDLE.toCueType())

        assertEquals(BellSound.INHALE, AudioCatalog.bellSoundFor(BreathHoldPhase.PREP_INHALE.toCueType()!!))
        assertEquals(BellSound.EXHALE, AudioCatalog.bellSoundFor(BreathHoldPhase.PREP_EXHALE.toCueType()!!))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(BreathHoldPhase.RELAX.toCueType()!!))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(BreathHoldPhase.DEEP_BREATH.toCueType()!!))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(BreathHoldPhase.HOLDING.toCueType()!!))
        assertEquals(BellSound.COMPLETION, AudioCatalog.bellSoundFor(BreathHoldPhase.COMPLETED.toCueType()!!))
        assertNull(BreathHoldPhase.IDLE.toCueType())
    }
}
