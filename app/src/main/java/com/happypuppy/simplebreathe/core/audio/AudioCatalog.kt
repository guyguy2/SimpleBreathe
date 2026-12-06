package com.happypuppy.simplebreathe.core.audio

import androidx.annotation.RawRes
import com.happypuppy.simplebreathe.R

enum class BellSound(
    @RawRes val rawResId: Int,
) {
    INHALE(R.raw.cue_inhale),
    EXHALE(R.raw.cue_exhale),
    NEUTRAL(R.raw.cue_bell),
    COMPLETION(R.raw.cue_end_bell),
}

enum class CueType(
    val speechText: String,
    val bellSound: BellSound = BellSound.NEUTRAL,
    val isCompletion: Boolean = false,
) {
    RELAX("Relax and get comfortable"),
    FOCUS("Focus on your breathing"),
    DEEP_BREATH("Take a comfortable deep breath"),
    INHALE("Breathe in", bellSound = BellSound.INHALE),
    HOLD("Hold"),
    EXHALE("Breathe out", bellSound = BellSound.EXHALE),
    COMPLETED("Well done", bellSound = BellSound.COMPLETION, isCompletion = true),
}

data class AmbientSoundTrack(
    val id: String,
    val displayName: String,
    @RawRes val rawResId: Int,
)

object AudioCatalog {
    const val TRACK_SOFT_RAIN = "soft_rain"
    const val TRACK_OCEAN_WAVES = "ocean_waves"
    const val TRACK_FOREST_WIND = "forest_wind"
    const val TRACK_WARM_DRONE = "warm_drone"

    val ambientTracks: List<AmbientSoundTrack> = listOf(
        AmbientSoundTrack(
            id = TRACK_SOFT_RAIN,
            displayName = "Soft Rain",
            rawResId = R.raw.ambient_soft_rain,
        ),
        AmbientSoundTrack(
            id = TRACK_OCEAN_WAVES,
            displayName = "Ocean Waves",
            rawResId = R.raw.ambient_ocean_waves,
        ),
        AmbientSoundTrack(
            id = TRACK_FOREST_WIND,
            displayName = "Forest Wind",
            rawResId = R.raw.ambient_forest_wind,
        ),
        AmbientSoundTrack(
            id = TRACK_WARM_DRONE,
            displayName = "Warm Drone",
            rawResId = R.raw.ambient_warm_drone,
        ),
    )

    fun findAmbientTrack(id: String?): AmbientSoundTrack? =
        id?.let { key -> ambientTracks.firstOrNull { it.id == key } }

    fun bellSoundFor(cue: CueType): BellSound = cue.bellSound
}
