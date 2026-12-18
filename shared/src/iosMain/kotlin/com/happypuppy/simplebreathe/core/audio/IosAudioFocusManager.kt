package com.happypuppy.simplebreathe.core.audio

import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionOptionKey
import platform.AVFAudio.AVAudioSessionInterruptionOptionShouldResume
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeEnded
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.AVFAudio.AVAudioSessionSilenceSecondaryAudioHintNotification
import platform.AVFAudio.AVAudioSessionSilenceSecondaryAudioHintTypeBegin
import platform.AVFAudio.AVAudioSessionSilenceSecondaryAudioHintTypeEnd
import platform.AVFAudio.AVAudioSessionSilenceSecondaryAudioHintTypeKey
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue
import platform.darwin.NSObjectProtocol

class IosAudioFocusManager : AudioFocusManager {
    private val observers = mutableListOf<NSObjectProtocol>()
    private var hasFocus: Boolean = false

    override fun requestFocus(onAction: (AudioFocusAction) -> Unit): Boolean {
        abandonFocus()
        val session = AVAudioSession.sharedInstance()
        IosAudioSessionHelper.activatePlaybackSessionAsync()

        val center = NSNotificationCenter.defaultCenter
        val mainQueue = NSOperationQueue.mainQueue

        observers += center.addObserverForName(
            name = AVAudioSessionInterruptionNotification,
            `object` = session,
            queue = mainQueue,
        ) { notification ->
            val userInfo = notification?.userInfo ?: return@addObserverForName
            val typeNum = userInfo[AVAudioSessionInterruptionTypeKey] as? NSNumber ?: return@addObserverForName
            when (typeNum.unsignedLongValue) {
                AVAudioSessionInterruptionTypeBegan -> {
                    onAction(AudioFocusAction.PAUSE_SESSION)
                }
                AVAudioSessionInterruptionTypeEnded -> {
                    IosAudioSessionHelper.activatePlaybackSessionAsync()
                    val optionsNum = userInfo[AVAudioSessionInterruptionOptionKey] as? NSNumber
                    val shouldResume = optionsNum != null &&
                        (optionsNum.unsignedLongValue and AVAudioSessionInterruptionOptionShouldResume) != 0uL
                    if (shouldResume) {
                        onAction(AudioFocusAction.RESTORE_VOLUME)
                    }
                }
            }
        }

        observers += center.addObserverForName(
            name = AVAudioSessionSilenceSecondaryAudioHintNotification,
            `object` = session,
            queue = mainQueue,
        ) { notification ->
            val userInfo = notification?.userInfo ?: return@addObserverForName
            val hintNum = userInfo[AVAudioSessionSilenceSecondaryAudioHintTypeKey] as? NSNumber
                ?: return@addObserverForName
            when (hintNum.unsignedLongValue) {
                AVAudioSessionSilenceSecondaryAudioHintTypeBegin -> {
                    onAction(AudioFocusAction.DUCK_AMBIENT)
                }
                AVAudioSessionSilenceSecondaryAudioHintTypeEnd -> {
                    onAction(AudioFocusAction.RESTORE_VOLUME)
                }
            }
        }

        observers += center.addObserverForName(
            name = AVAudioSessionRouteChangeNotification,
            `object` = session,
            queue = mainQueue,
        ) { notification ->
            val userInfo = notification?.userInfo ?: return@addObserverForName
            val reasonNum = userInfo[AVAudioSessionRouteChangeReasonKey] as? NSNumber
                ?: return@addObserverForName
            if (reasonNum.unsignedLongValue == AVAudioSessionRouteChangeReasonOldDeviceUnavailable) {
                onAction(AudioFocusAction.PAUSE_SESSION)
            }
        }

        hasFocus = true
        return true
    }

    override fun abandonFocus() {
        val center = NSNotificationCenter.defaultCenter
        observers.forEach { center.removeObserver(it) }
        observers.clear()
        if (hasFocus) {
            hasFocus = false
            IosAudioSessionHelper.deactivateSessionAsync()
        }
    }
}
