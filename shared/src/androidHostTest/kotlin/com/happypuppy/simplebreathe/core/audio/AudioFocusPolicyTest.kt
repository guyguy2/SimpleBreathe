package com.happypuppy.simplebreathe.core.audio

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioFocusPolicyTest {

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
}
