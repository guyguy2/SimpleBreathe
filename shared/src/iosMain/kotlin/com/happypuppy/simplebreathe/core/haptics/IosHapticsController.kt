package com.happypuppy.simplebreathe.core.haptics

import com.happypuppy.simplebreathe.core.audio.CueType
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreHaptics.CHHapticEngine
import platform.CoreHaptics.CHHapticEvent
import platform.CoreHaptics.CHHapticEventParameter
import platform.CoreHaptics.CHHapticEventParameterIDHapticIntensity
import platform.CoreHaptics.CHHapticEventParameterIDHapticSharpness
import platform.CoreHaptics.CHHapticEventTypeHapticTransient
import platform.CoreHaptics.CHHapticPattern
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class)
class IosHapticsController : HapticsController {
    private val supportsCoreHaptics: Boolean =
        CHHapticEngine.capabilitiesForHardware().supportsHaptics
    private var hapticEngine: CHHapticEngine? = null

    // Keep toggle enabled on iOS so user preference persists cleanly across devices and backups.
    override val hasVibrator: Boolean = true

    override fun triggerForCue(cue: CueType, enabled: Boolean) {
        if (!enabled) return
        if (cue == CueType.RELAX || cue == CueType.FOCUS || cue == CueType.DEEP_BREATH) return

        dispatch_async(dispatch_get_main_queue()) {
            if (supportsCoreHaptics && playCoreHapticsPattern(cue)) {
                return@dispatch_async
            }
            playUiKitFallback(cue)
        }
    }

    private fun ensureEngine(): CHHapticEngine? {
        val existing = hapticEngine
        if (existing != null) return existing
        return runCatching {
            val engine = CHHapticEngine(andReturnError = null)
            engine.resetHandler = {
                runCatching { engine.startAndReturnError(null) }
            }
            engine.stoppedHandler = { _ ->
                hapticEngine = null
            }
            if (engine.startAndReturnError(null)) {
                hapticEngine = engine
                engine
            } else {
                null
            }
        }.getOrNull()
    }

    private fun playCoreHapticsPattern(cue: CueType): Boolean {
        val engine = ensureEngine() ?: return false
        val events = when (cue) {
            CueType.INHALE -> listOf(transientEvent(time = 0.0, intensity = 0.65f, sharpness = 0.45f))
            CueType.HOLD -> listOf(
                transientEvent(time = 0.0, intensity = 0.50f, sharpness = 0.40f),
                transientEvent(time = 0.09, intensity = 0.50f, sharpness = 0.40f),
            )
            CueType.EXHALE -> listOf(transientEvent(time = 0.0, intensity = 0.45f, sharpness = 0.30f))
            CueType.COMPLETED -> listOf(
                transientEvent(time = 0.0, intensity = 0.55f, sharpness = 0.45f),
                transientEvent(time = 0.11, intensity = 0.70f, sharpness = 0.55f),
                transientEvent(time = 0.22, intensity = 0.90f, sharpness = 0.65f),
            )
            CueType.RELAX, CueType.FOCUS, CueType.DEEP_BREATH -> emptyList()
        }
        if (events.isEmpty()) return true
        return runCatching {
            val pattern = CHHapticPattern(events = events, parameters = emptyList<Any>(), error = null)
            val player = engine.createPlayerWithPattern(pattern, error = null) ?: return false
            player.startAtTime(0.0, error = null)
        }.getOrDefault(false)
    }

    private fun transientEvent(time: Double, intensity: Float, sharpness: Float): CHHapticEvent =
        CHHapticEvent(
            eventType = CHHapticEventTypeHapticTransient,
            parameters = listOf(
                CHHapticEventParameter(
                    parameterID = CHHapticEventParameterIDHapticIntensity,
                    value = intensity,
                ),
                CHHapticEventParameter(
                    parameterID = CHHapticEventParameterIDHapticSharpness,
                    value = sharpness,
                ),
            ),
            relativeTime = time,
        )

    private fun playUiKitFallback(cue: CueType) {
        when (cue) {
            CueType.INHALE -> {
                val generator = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
                generator.prepare()
                generator.impactOccurred()
            }
            CueType.HOLD, CueType.EXHALE -> {
                val generator = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
                generator.prepare()
                generator.impactOccurred()
            }
            CueType.COMPLETED -> {
                val generator = UINotificationFeedbackGenerator()
                generator.prepare()
                generator.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
            }
            CueType.RELAX, CueType.FOCUS, CueType.DEEP_BREATH -> Unit
        }
    }
}
