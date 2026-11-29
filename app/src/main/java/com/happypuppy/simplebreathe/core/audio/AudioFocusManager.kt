package com.happypuppy.simplebreathe.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build

enum class AudioFocusAction {
    NONE,
    PAUSE_SESSION,
    DUCK_AMBIENT,
    RESTORE_VOLUME,
}

object AudioFocusPolicy {
    fun mapFocusChange(focusChange: Int): AudioFocusAction = when (focusChange) {
        AudioManager.AUDIOFOCUS_LOSS,
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
        -> AudioFocusAction.PAUSE_SESSION

        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> AudioFocusAction.DUCK_AMBIENT
        AudioManager.AUDIOFOCUS_GAIN -> AudioFocusAction.RESTORE_VOLUME
        else -> AudioFocusAction.NONE
    }
}

class AudioFocusManager(
    context: Context,
) {
    private val audioManager = context.applicationContext
        .getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var focusRequest: AudioFocusRequest? = null
    private var activeListener: AudioManager.OnAudioFocusChangeListener? = null
    private var hasFocus: Boolean = false

    fun requestFocus(onAction: (AudioFocusAction) -> Unit): Boolean {
        abandonFocus()
        val listener = AudioManager.OnAudioFocusChangeListener { change ->
            val action = AudioFocusPolicy.mapFocusChange(change)
            if (action != AudioFocusAction.NONE) {
                onAction(action)
            }
        }
        activeListener = listener

        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener(listener)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                listener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            )
        }

        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    fun abandonFocus() {
        if (!hasFocus && activeListener == null && focusRequest == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            activeListener?.let { audioManager.abandonAudioFocus(it) }
        }
        activeListener = null
        hasFocus = false
    }
}
