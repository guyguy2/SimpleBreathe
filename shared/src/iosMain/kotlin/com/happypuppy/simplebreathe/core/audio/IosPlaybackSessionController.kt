package com.happypuppy.simplebreathe.core.audio

import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

class IosPlaybackSessionController(
    private val serviceBridge: BreathingServiceBridge,
) : PlaybackSessionController {
    private var commandsRegistered: Boolean = false
    private var isCurrentlyPaused: Boolean = false
    private var playTarget: Any? = null
    private var pauseTarget: Any? = null
    private var toggleTarget: Any? = null
    private var stopTarget: Any? = null

    override fun startOrUpdate(title: String, isPaused: Boolean) {
        dispatch_async(dispatch_get_main_queue()) {
            isCurrentlyPaused = isPaused
            registerCommandsIfNeeded()

            val info = mutableMapOf<Any?, Any?>(
                MPMediaItemPropertyTitle to title,
                MPMediaItemPropertyArtist to "Simple Breathe",
                MPNowPlayingInfoPropertyPlaybackRate to if (isPaused) 0.0 else 1.0,
            )
            MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = info
        }
    }

    override fun stop() {
        dispatch_async(dispatch_get_main_queue()) {
            unregisterCommands()
            MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
            isCurrentlyPaused = false
        }
    }

    private fun registerCommandsIfNeeded() {
        if (commandsRegistered) return
        commandsRegistered = true

        val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()

        commandCenter.playCommand.enabled = true
        playTarget = commandCenter.playCommand.addTargetWithHandler { _ ->
            if (isCurrentlyPaused) {
                serviceBridge.onTogglePause?.invoke()
            }
            MPRemoteCommandHandlerStatusSuccess
        }

        commandCenter.pauseCommand.enabled = true
        pauseTarget = commandCenter.pauseCommand.addTargetWithHandler { _ ->
            if (!isCurrentlyPaused) {
                serviceBridge.onTogglePause?.invoke()
            }
            MPRemoteCommandHandlerStatusSuccess
        }

        commandCenter.togglePlayPauseCommand.enabled = true
        toggleTarget = commandCenter.togglePlayPauseCommand.addTargetWithHandler { _ ->
            serviceBridge.onTogglePause?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }

        commandCenter.stopCommand.enabled = true
        stopTarget = commandCenter.stopCommand.addTargetWithHandler { _ ->
            serviceBridge.onStopSession?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
    }

    private fun unregisterCommands() {
        if (!commandsRegistered) return
        commandsRegistered = false
        val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()

        playTarget?.let { commandCenter.playCommand.removeTarget(it) }
        pauseTarget?.let { commandCenter.pauseCommand.removeTarget(it) }
        toggleTarget?.let { commandCenter.togglePlayPauseCommand.removeTarget(it) }
        stopTarget?.let { commandCenter.stopCommand.removeTarget(it) }

        playTarget = null
        pauseTarget = null
        toggleTarget = null
        stopTarget = null

        commandCenter.playCommand.enabled = false
        commandCenter.pauseCommand.enabled = false
        commandCenter.togglePlayPauseCommand.enabled = false
        commandCenter.stopCommand.enabled = false
    }
}
