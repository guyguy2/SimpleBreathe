package com.happypuppy.simplebreathe.core.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

class AndroidAmbientSoundPlayer(
    private val context: Context,
) : AmbientSoundPlayer {
    private var player: ExoPlayer? = null
    private var currentTrackId: String? = null
    private var userGain: Float = 0.5f
    private var duckMultiplier: Float = 1.0f
    private var isMuted: Boolean = false
    private var isPausedBySession: Boolean = false

    fun getOrCreatePlayer(): ExoPlayer {
        val existing = player
        if (existing != null) return existing
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        return ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(audioAttributes, false)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
                player = this
            }
    }

    override fun startOrUpdate(trackId: String?, gain: Float, muted: Boolean) {
        userGain = gain.coerceIn(0f, 1f)
        isMuted = muted
        val track = AudioCatalog.findAmbientTrack(trackId)
        if (track == null) {
            currentTrackId = null
            player?.stop()
            player?.clearMediaItems()
            return
        }

        val exo = getOrCreatePlayer()
        if (currentTrackId != track.id) {
            currentTrackId = track.id
            val uri = Uri.parse("android.resource://${context.packageName}/${track.rawResId}")
            exo.setMediaItem(MediaItem.fromUri(uri))
            exo.repeatMode = Player.REPEAT_MODE_ONE
            exo.prepare()
        }
        applyEffectiveVolume()
        if (!isPausedBySession) {
            exo.playWhenReady = true
            exo.play()
        }
    }

    override fun setGain(gain: Float) {
        userGain = gain.coerceIn(0f, 1f)
        applyEffectiveVolume()
    }

    override fun setMuted(muted: Boolean) {
        isMuted = muted
        applyEffectiveVolume()
    }

    override fun setDucking(ducked: Boolean) {
        duckMultiplier = if (ducked) AmbientSoundPlayer.DUCK_MULTIPLIER else 1.0f
        applyEffectiveVolume()
    }

    override fun pause() {
        isPausedBySession = true
        player?.pause()
    }

    override fun resume() {
        isPausedBySession = false
        if (currentTrackId != null) {
            applyEffectiveVolume()
            player?.play()
        }
    }

    override fun stop() {
        isPausedBySession = false
        currentTrackId = null
        duckMultiplier = 1.0f
        player?.stop()
        player?.clearMediaItems()
    }

    override fun release() {
        stop()
        player?.release()
        player = null
    }

    private fun applyEffectiveVolume() {
        val effective = if (isMuted) 0f else (userGain * duckMultiplier).coerceIn(0f, 1f)
        player?.volume = effective
    }
}
