package com.happypuppy.simplebreathe.core.audio

import com.happypuppy.simplebreathe.shared.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidAudioResourcesTest {

    @Test
    fun `all bell sounds resolve to distinct non-zero raw resources`() {
        assertEquals(R.raw.cue_inhale, BellSound.INHALE.rawResId)
        assertEquals(R.raw.cue_exhale, BellSound.EXHALE.rawResId)
        assertEquals(R.raw.cue_bell, BellSound.NEUTRAL.rawResId)
        assertEquals(R.raw.cue_end_bell, BellSound.COMPLETION.rawResId)
        assertNotEquals(BellSound.INHALE.rawResId, BellSound.EXHALE.rawResId)

        val ids = BellSound.entries.map { it.rawResId }
        ids.forEach { assertTrue(it != 0) }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun `all ambient tracks resolve to distinct non-zero raw resources`() {
        val ids = AudioCatalog.ambientTracks.map { it.rawResId }
        ids.forEach { assertTrue(it != 0) }
        assertEquals(4, ids.distinct().size)
    }
}
