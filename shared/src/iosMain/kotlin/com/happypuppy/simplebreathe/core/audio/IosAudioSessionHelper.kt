package com.happypuppy.simplebreathe.core.audio

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.setActive
import platform.darwin.dispatch_async
import platform.darwin.dispatch_queue_create

@OptIn(ExperimentalForeignApi::class)
internal object IosAudioSessionHelper {
    val audioQueue = dispatch_queue_create("com.happypuppy.simplebreathe.audio", null)

    fun activatePlaybackSessionOnAudioQueue() {
        runCatching {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayback, error = null)
            session.setActive(true, error = null)
        }
    }

    fun activatePlaybackSessionAsync(onReady: (() -> Unit)? = null) {
        dispatch_async(audioQueue) {
            activatePlaybackSessionOnAudioQueue()
            onReady?.invoke()
        }
    }

    fun deactivateSessionAsync() {
        dispatch_async(audioQueue) {
            runCatching {
                AVAudioSession.sharedInstance().setActive(
                    active = false,
                    withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation,
                    error = null,
                )
            }
        }
    }
}
