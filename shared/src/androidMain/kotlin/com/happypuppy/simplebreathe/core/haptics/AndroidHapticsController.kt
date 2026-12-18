package com.happypuppy.simplebreathe.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.happypuppy.simplebreathe.core.audio.CueType

class AndroidHapticsController(
    context: Context,
) : HapticsController {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.applicationContext
            .getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    override val hasVibrator: Boolean
        get() = vibrator?.hasVibrator() == true

    override fun triggerForCue(cue: CueType, enabled: Boolean) {
        if (!enabled || !hasVibrator) return
        val vib = vibrator ?: return
        when (cue) {
            CueType.INHALE -> vibrateOneShot(vib, durationMs = 55L, amplitude = 110)
            CueType.HOLD -> vibrateWaveform(
                vib,
                timings = longArrayOf(0L, 35L, 60L, 35L),
                amplitudes = intArrayOf(0, 90, 0, 90),
            )
            CueType.EXHALE -> vibrateOneShot(vib, durationMs = 75L, amplitude = 75)
            CueType.COMPLETED -> vibrateWaveform(
                vib,
                timings = longArrayOf(0L, 45L, 70L, 45L, 70L, 90L),
                amplitudes = intArrayOf(0, 100, 0, 120, 0, 150),
            )
            CueType.RELAX, CueType.FOCUS, CueType.DEEP_BREATH -> Unit
        }
    }

    private fun vibrateOneShot(vib: Vibrator, durationMs: Long, amplitude: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createOneShot(
                durationMs,
                if (vib.hasAmplitudeControl()) amplitude else VibrationEffect.DEFAULT_AMPLITUDE,
            )
            vib.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(durationMs)
        }
    }

    private fun vibrateWaveform(vib: Vibrator, timings: LongArray, amplitudes: IntArray) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (vib.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            vib.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(timings, -1)
        }
    }
}
