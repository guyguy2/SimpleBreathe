package com.happypuppy.simplebreathe.core.audio

import com.happypuppy.simplebreathe.domain.model.CueMode
import kotlinx.cinterop.ExperimentalForeignApi
import platform.darwin.dispatch_sync
import kotlin.test.Test
import kotlin.test.assertFalse

@OptIn(ExperimentalForeignApi::class)
class IosAudioPlayersTest {

    @Test
    fun ambientStartImmediatelyFollowedByStopLeavesNoActivePlayer() {
        val player = IosAmbientSoundPlayer()
        player.startOrUpdate(
            trackId = AudioCatalog.TRACK_SOFT_RAIN,
            gain = 0.6f,
            muted = false,
        )
        player.stop()

        dispatch_sync(IosAudioSessionHelper.audioQueue) {
            // Drain queued audio tasks to verify stale startOrUpdate blocks aborted.
        }

        assertFalse(player.hasActivePlayerForTesting())
    }

    @Test
    fun cuePlayImmediatelyFollowedByStopAndReleaseDrainsSafely() {
        val cuePlayer = IosAudioCuePlayer()
        cuePlayer.playCue(cue = CueType.INHALE, mode = CueMode.BELL, muted = false)
        cuePlayer.playCue(cue = CueType.EXHALE, mode = CueMode.VOICE, muted = false)
        cuePlayer.stopCurrent()
        cuePlayer.release()

        dispatch_sync(IosAudioSessionHelper.audioQueue) {
            // Drain queued audio tasks.
        }
    }
}
