package com.happypuppy.simplebreathe.core.audio

import com.happypuppy.simplebreathe.domain.model.CueMode
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.AVSpeechUtteranceDefaultSpeechRate
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class, ExperimentalAtomicApi::class)
class IosAudioCuePlayer : AudioCuePlayer {
    private val cueGeneration = AtomicLong(0L)
    private val bellPlayers = mutableMapOf<BellSound, AVAudioPlayer>()
    private var activeBellPlayer: AVAudioPlayer? = null
    private var synthesizer: AVSpeechSynthesizer? = null

    override fun prepare(mode: CueMode) {
        when (mode) {
            CueMode.BELL -> dispatch_async(IosAudioSessionHelper.audioQueue) { preloadBells() }
            CueMode.VOICE -> dispatch_async(dispatch_get_main_queue()) { ensureSynthesizer() }
            CueMode.OFF -> Unit
        }
    }

    override fun playCue(cue: CueType, mode: CueMode, muted: Boolean) {
        if (muted || mode == CueMode.OFF) return
        val token = cueGeneration.load()
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            if (cueGeneration.load() != token) return@dispatch_async
            IosAudioSessionHelper.activatePlaybackSessionOnAudioQueue()
            if (cueGeneration.load() != token) return@dispatch_async
            when (mode) {
                CueMode.OFF -> Unit
                CueMode.BELL -> playBell(AudioCatalog.bellSoundFor(cue))
                CueMode.VOICE -> dispatch_async(dispatch_get_main_queue()) {
                    if (cueGeneration.load() != token) return@dispatch_async
                    speak(cue.speechText)
                }
            }
        }
    }

    override fun stopCurrent() {
        cueGeneration.addAndFetch(1L)
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            runCatching {
                activeBellPlayer?.stop()
                activeBellPlayer = null
            }
        }
        dispatch_async(dispatch_get_main_queue()) {
            runCatching {
                synthesizer?.let { synth ->
                    if (synth.speaking) {
                        synth.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
                    }
                }
            }
        }
    }

    override fun release() {
        cueGeneration.addAndFetch(1L)
        dispatch_async(IosAudioSessionHelper.audioQueue) {
            runCatching {
                activeBellPlayer?.stop()
                activeBellPlayer = null
                bellPlayers.values.forEach { it.stop() }
                bellPlayers.clear()
            }
        }
        dispatch_async(dispatch_get_main_queue()) {
            runCatching {
                synthesizer?.let { synth ->
                    if (synth.speaking) {
                        synth.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
                    }
                }
                synthesizer = null
            }
        }
    }

    private fun preloadBells() {
        BellSound.entries.forEach { sound ->
            if (!bellPlayers.containsKey(sound)) {
                val url = NSBundle.mainBundle.URLForResource(
                    name = sound.resourceName,
                    withExtension = "wav",
                ) ?: return@forEach
                val player = runCatching {
                    AVAudioPlayer(contentsOfURL = url, error = null)
                }.getOrNull() ?: return@forEach
                player.volume = 0.9f
                player.prepareToPlay()
                bellPlayers[sound] = player
            }
        }
    }

    private fun playBell(sound: BellSound) {
        preloadBells()
        runCatching {
            activeBellPlayer?.stop()
            val player = bellPlayers[sound] ?: return@runCatching
            player.currentTime = 0.0
            player.volume = 0.9f
            activeBellPlayer = player
            player.play()
        }
    }

    private fun ensureSynthesizer(): AVSpeechSynthesizer =
        synthesizer ?: AVSpeechSynthesizer().also { synthesizer = it }

    private fun speak(text: String) {
        if (text.isBlank()) return
        runCatching {
            val synth = ensureSynthesizer()
            if (synth.speaking) {
                synth.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
            }
            val langTag = NSLocale.currentLocale.localeIdentifier.replace('_', '-')
            val voice = AVSpeechSynthesisVoice.voiceWithLanguage(langTag)
                ?: AVSpeechSynthesisVoice.voiceWithLanguage("en-US")
            val utterance = AVSpeechUtterance(string = text).apply {
                this.voice = voice
                this.rate = AVSpeechUtteranceDefaultSpeechRate * 0.92f
            }
            synth.speakUtterance(utterance)
        }
    }
}
