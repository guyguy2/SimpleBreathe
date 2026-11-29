package com.happypuppy.simplebreathe.core.audio

import android.media.AudioManager
import org.junit.Assert.assertEquals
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
}
