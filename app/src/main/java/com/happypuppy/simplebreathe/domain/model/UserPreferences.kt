package com.happypuppy.simplebreathe.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class CueMode {
    OFF,
    BELL,
    VOICE,
}

@Serializable
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val cueMode: CueMode = CueMode.BELL,
    val natureSoundId: String? = null,
    val natureSoundGain: Float = 0.5f,
    val vibrationEnabled: Boolean = true,
    val startInstantly: Boolean = false,
    val hideCountdown: Boolean = false,
    val hideTimer: Boolean = false,
    val hideCycleIndicator: Boolean = false,
)
