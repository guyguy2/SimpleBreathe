package com.happypuppy.simplebreathe.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.speech.tts.TextToSpeech
import com.happypuppy.simplebreathe.domain.model.CueMode
import java.util.EnumMap
import java.util.Locale

class AndroidAudioCuePlayer(
    private val context: Context,
) : AudioCuePlayer {
    private val lock = Any()
    private var soundPool: SoundPool? = null
    private val bellSoundIds = EnumMap<BellSound, Int>(BellSound::class.java)
    private val loadedSoundIds = mutableSetOf<Int>()
    private var pendingBellSound: BellSound? = null
    private var activeStreamId: Int = 0

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeech: String? = null

    override fun prepare(mode: CueMode) {
        when (mode) {
            CueMode.BELL -> ensureSoundPool()
            CueMode.VOICE -> ensureTts()
            CueMode.OFF -> Unit
        }
    }

    override fun playCue(cue: CueType, mode: CueMode, muted: Boolean) {
        if (muted || mode == CueMode.OFF) return
        when (mode) {
            CueMode.OFF -> Unit
            CueMode.BELL -> playBell(AudioCatalog.bellSoundFor(cue))
            CueMode.VOICE -> speak(cue.speechText)
        }
    }

    override fun stopCurrent() {
        synchronized(lock) {
            pendingBellSound = null
            if (activeStreamId != 0) {
                soundPool?.stop(activeStreamId)
                activeStreamId = 0
            }
        }
        pendingSpeech = null
        if (ttsReady) {
            tts?.stop()
        }
    }

    override fun release() {
        stopCurrent()
        synchronized(lock) {
            soundPool?.release()
            soundPool = null
            bellSoundIds.clear()
            loadedSoundIds.clear()
            pendingBellSound = null
        }

        tts?.shutdown()
        tts = null
        ttsReady = false
    }

    private fun ensureSoundPool() {
        synchronized(lock) {
            if (soundPool != null) return
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { loadedPool, sampleId, status ->
                synchronized(lock) {
                    if (loadedPool !== soundPool || status != 0) return@setOnLoadCompleteListener
                    loadedSoundIds.add(sampleId)
                    val pending = pendingBellSound
                    if (pending != null && bellSoundIds[pending] == sampleId) {
                        pendingBellSound = null
                        if (activeStreamId != 0) {
                            loadedPool.stop(activeStreamId)
                            activeStreamId = 0
                        }
                        activeStreamId = loadedPool.play(sampleId, 0.9f, 0.9f, 1, 0, 1.0f)
                    }
                }
            }
            soundPool = pool
            val appContext = context.applicationContext
            BellSound.entries.forEach { sound ->
                bellSoundIds[sound] = pool.load(appContext, sound.rawResId, 1)
            }
        }
    }

    private fun playBell(sound: BellSound) {
        ensureSoundPool()
        synchronized(lock) {
            val pool = soundPool ?: return
            if (activeStreamId != 0) {
                pool.stop(activeStreamId)
                activeStreamId = 0
            }
            val soundId = bellSoundIds[sound] ?: 0
            if (soundId != 0 && loadedSoundIds.contains(soundId)) {
                pendingBellSound = null
                activeStreamId = pool.play(soundId, 0.9f, 0.9f, 1, 0, 1.0f)
            } else if (soundId != 0) {
                pendingBellSound = sound
            }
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
