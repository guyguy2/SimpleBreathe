package com.happypuppy.simplebreathe.core.audio

import com.happypuppy.simplebreathe.domain.model.CueMode
import kotlin.concurrent.Volatile

enum class AudioFocusAction {
    NONE,
    PAUSE_SESSION,
    DUCK_AMBIENT,
    RESTORE_VOLUME,
}

interface AudioCuePlayer {
    fun prepare(mode: CueMode)
    fun playCue(cue: CueType, mode: CueMode, muted: Boolean)
    fun stopCurrent()
    fun release()
}

interface AmbientSoundPlayer {
    fun startOrUpdate(trackId: String?, gain: Float, muted: Boolean)
    fun setGain(gain: Float)
    fun setMuted(muted: Boolean)
    fun setDucking(ducked: Boolean)
    fun pause()
    fun resume()
    fun stop()
    fun release()

    companion object {
        const val DUCK_MULTIPLIER = 0.25f
    }
}

interface AudioFocusManager {
    fun requestFocus(onAction: (AudioFocusAction) -> Unit): Boolean
    fun abandonFocus()
}

/**
 * Decouples notification / lock-screen media actions (Pause/Resume/Stop) from the active Session ViewModel.
 */
class BreathingServiceBridge {
    @Volatile
    var onTogglePause: (() -> Unit)? = null

    @Volatile
    var onStopSession: (() -> Unit)? = null

    fun clearCallbacks() {
        onTogglePause = null
        onStopSession = null
    }
}

interface PlaybackSessionController {
    fun startOrUpdate(title: String, isPaused: Boolean)
    fun stop()
}
