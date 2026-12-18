package com.happypuppy.simplebreathe.core.haptics

import com.happypuppy.simplebreathe.core.audio.CueType

interface HapticsController {
    val hasVibrator: Boolean
    fun triggerForCue(cue: CueType, enabled: Boolean)
}
