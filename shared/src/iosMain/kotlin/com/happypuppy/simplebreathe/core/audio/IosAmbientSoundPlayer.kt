package com.happypuppy.simplebreathe.core.audio

import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSBundle
import platform.darwin.dispatch_async
import platform.darwin.dispatch_sync

@OptIn(ExperimentalForeignApi::class, ExperimentalAtomicApi::class)
class IosAmbientSoundPlayer : AmbientSoundPlayer {
    private val generation = AtomicLong(0L)
    private var player: AVAudioPlayer? = null
    private var currentTrackId: String? = null
    private var userGain: Float = 0.5f
    private var duckMultiplier: Float = 1.0f
    private var isMuted: Boolean = false
    private var isPausedBySession: Boolean = false

    override fun startOrUpdate(trackId: String?, gain: Float, muted: Boolean) {
        val token = generation.addAndFetch(1L)
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            if (generation.load() != token) return@dispatch_async
            userGain = gain.coerceIn(0f, 1f)
            isMuted = muted
            val track = AudioCatalog.findAmbientTrack(trackId)
            if (track == null) {
                currentTrackId = null
                player?.stop()
                player = null
                return@dispatch_async
            }

            runCatching {
                IosAudioSessionHelper.activatePlaybackSessionOnAudioQueue()
                if (generation.load() != token) return@dispatch_async
                if (currentTrackId != track.id || player == null) {
                    player?.stop()
                    player = null
                    currentTrackId = null
                    val url = NSBundle.mainBundle.URLForResource(
                        name = track.resourceName,
                        withExtension = "wav",
                    ) ?: return@dispatch_async
                    val newPlayer = AVAudioPlayer(contentsOfURL = url, error = null)
                    newPlayer.numberOfLoops = -1
                    newPlayer.prepareToPlay()
                    if (generation.load() != token) return@dispatch_async
                    currentTrackId = track.id
                    player = newPlayer
                }

                applyEffectiveVolume()
                if (generation.load() != token) return@dispatch_async
                if (!isPausedBySession) {
                    player?.play()
                }
            }
        }
    }

    override fun setGain(gain: Float) {
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            userGain = gain.coerceIn(0f, 1f)
            applyEffectiveVolume()
        }
    }

    override fun setMuted(muted: Boolean) {
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            isMuted = muted
            applyEffectiveVolume()
        }
    }

    override fun setDucking(ducked: Boolean) {
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            duckMultiplier = if (ducked) AmbientSoundPlayer.DUCK_MULTIPLIER else 1.0f
            applyEffectiveVolume()
        }
    }

    override fun pause() {
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            isPausedBySession = true
            player?.pause()
        }
    }

    override fun resume() {
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            isPausedBySession = false
            if (currentTrackId != null) {
                applyEffectiveVolume()
                player?.play()
            }
        }
    }

    override fun stop() {
        generation.addAndFetch(1L)
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            isPausedBySession = false
            currentTrackId = null
            duckMultiplier = 1.0f
            player?.stop()
            player = null
        }
    }

    override fun release() {
        stop()
    }

    internal fun hasActivePlayerForTesting(): Boolean {
        var active = false
        dispatch_sync(IosAudioSessionHelper.audioQueue) {
            active = player != null || currentTrackId != null
        }
        return active
    }

    private fun applyEffectiveVolume() {
        val effective = if (isMuted) 0f else (userGain * duckMultiplier).coerceIn(0f, 1f)
        player?.volume = effective
    }
}
