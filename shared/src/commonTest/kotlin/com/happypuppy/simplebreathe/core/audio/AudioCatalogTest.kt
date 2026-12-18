package com.happypuppy.simplebreathe.core.audio

import com.happypuppy.simplebreathe.domain.engine.BreathHoldPhase
import com.happypuppy.simplebreathe.domain.engine.SessionPhase
import com.happypuppy.simplebreathe.feature.session.toCueType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AudioCatalogTest {

    @Test
    fun ambientCatalogContainsFourUniqueTracksAndResolvesById() {
        val ids = AudioCatalog.ambientTracks.map { it.id }
        assertEquals(4, ids.size)
        assertEquals(4, ids.distinct().size)

        val resourceNames = AudioCatalog.ambientTracks.map { it.resourceName }
        assertEquals(4, resourceNames.distinct().size)
        resourceNames.forEach { assertTrue(it.isNotBlank()) }

        assertNotNull(AudioCatalog.findAmbientTrack(AudioCatalog.TRACK_SOFT_RAIN))
        assertNotNull(AudioCatalog.findAmbientTrack(AudioCatalog.TRACK_OCEAN_WAVES))
        assertNotNull(AudioCatalog.findAmbientTrack(AudioCatalog.TRACK_FOREST_WIND))
        assertNotNull(AudioCatalog.findAmbientTrack(AudioCatalog.TRACK_WARM_DRONE))
        assertNull(AudioCatalog.findAmbientTrack(null))
        assertNull(AudioCatalog.findAmbientTrack("unknown_track"))
    }

    @Test
    fun cueTypesHaveNonBlankSpeechTextAndOnlyCompletedIsMarkedCompletion() {
        CueType.entries.forEach { cue ->
            assertTrue(cue.speechText.isNotBlank())
        }
        assertEquals(listOf(CueType.COMPLETED), CueType.entries.filter { it.isCompletion })
    }

    @Test
    fun inhaleAndExhaleCuesResolveToDistinctBellSoundsAndResourceNames() {
        val inhaleBell = AudioCatalog.bellSoundFor(CueType.INHALE)
        val exhaleBell = AudioCatalog.bellSoundFor(CueType.EXHALE)

        assertEquals(BellSound.INHALE, inhaleBell)
        assertEquals(BellSound.EXHALE, exhaleBell)
        assertNotEquals(inhaleBell, exhaleBell)
        assertNotEquals(inhaleBell.resourceName, exhaleBell.resourceName)
    }

    @Test
    fun holdIntroAndCompletionCuesMapCleanlyAndAllBellSoundsHaveUniqueResources() {
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(CueType.HOLD))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(CueType.RELAX))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(CueType.FOCUS))
        assertEquals(BellSound.NEUTRAL, AudioCatalog.bellSoundFor(CueType.DEEP_BREATH))
        assertEquals(BellSound.COMPLETION, AudioCatalog.bellSoundFor(CueType.COMPLETED))

        assertEquals("cue_inhale", BellSound.INHALE.resourceName)
        assertEquals("cue_exhale", BellSound.EXHALE.resourceName)
        assertEquals("cue_bell", BellSound.NEUTRAL.resourceName)
        assertEquals("cue_end_bell", BellSound.COMPLETION.resourceName)

        val names = BellSound.entries.map { it.resourceName }
        assertEquals(names.size, names.distinct().size)
    }

    @Test
    fun breathingAndBreathHoldPhasesMapToExpectedBellSounds() {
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
