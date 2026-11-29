package com.happypuppy.simplebreathe.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import com.happypuppy.simplebreathe.R
import com.happypuppy.simplebreathe.domain.model.CueMode
import java.util.Locale

class AudioCuePlayer(
    private val context: Context,
) {
    private var soundPool: SoundPool? = null
    private var bellSoundId: Int = 0
    private var endBellSoundId: Int = 0
    private var bellLoaded: Boolean = false
    private var endBellLoaded: Boolean = false
    private var activeStreamId: Int = 0

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeech: String? = null

    fun prepare(mode: CueMode) {
        when (mode) {
            CueMode.BELL -> ensureSoundPool()
            CueMode.VOICE -> ensureTts()
            CueMode.OFF -> Unit
        }
    }

    fun playCue(cue: CueType, mode: CueMode, muted: Boolean) {
        if (muted || mode == CueMode.OFF) return
        when (mode) {
            CueMode.OFF -> Unit
            CueMode.BELL -> playBell(isCompletion = cue.isCompletion)
            CueMode.VOICE -> speak(cue.speechText)
        }
    }

    fun stopCurrent() {
        if (activeStreamId != 0) {
            soundPool?.stop(activeStreamId)
            activeStreamId = 0
        }
        pendingSpeech = null
        if (ttsReady) {
            tts?.stop()
        }
    }

    fun release() {
        stopCurrent()
        soundPool?.release()
        soundPool = null
        bellSoundId = 0
        endBellSoundId = 0
        bellLoaded = false
        endBellLoaded = false

        tts?.shutdown()
        tts = null
        ttsReady = false
    }

    private fun ensureSoundPool() {
        if (soundPool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(attrs)
            .build()
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                if (sampleId == bellSoundId) bellLoaded = true
                if (sampleId == endBellSoundId) endBellLoaded = true
            }
        }
        bellSoundId = pool.load(context.applicationContext, R.raw.cue_bell, 1)
        endBellSoundId = pool.load(context.applicationContext, R.raw.cue_end_bell, 1)
        soundPool = pool
    }

    private fun playBell(isCompletion: Boolean) {
        ensureSoundPool()
        val pool = soundPool ?: return
        if (activeStreamId != 0) {
            pool.stop(activeStreamId)
            activeStreamId = 0
        }
        val soundId = if (isCompletion) endBellSoundId else bellSoundId
        val loaded = if (isCompletion) endBellLoaded else bellLoaded
        if (soundId != 0 && loaded) {
            activeStreamId = pool.play(soundId, 0.9f, 0.9f, 1, 0, 1.0f)
        }
    }

    private fun ensureTts() {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.setSpeechRate(0.92f)
                ttsReady = true
                val queued = pendingSpeech
                pendingSpeech = null
                if (queued != null) {
                    tts?.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "cue_${System.nanoTime()}")
                }
            }
        }
    }

    private fun speak(text: String) {
        ensureTts()
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cue_${System.nanoTime()}")
        } else {
            pendingSpeech = text
        }
    }
}
