package com.happypuppy.simplebreathe.core.audio

enum class BellSound(
    val resourceName: String,
) {
    INHALE("cue_inhale"),
    EXHALE("cue_exhale"),
    NEUTRAL("cue_bell"),
    COMPLETION("cue_end_bell"),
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
    val resourceName: String,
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
            resourceName = "ambient_soft_rain",
        ),
        AmbientSoundTrack(
            id = TRACK_OCEAN_WAVES,
            displayName = "Ocean Waves",
            resourceName = "ambient_ocean_waves",
        ),
        AmbientSoundTrack(
            id = TRACK_FOREST_WIND,
            displayName = "Forest Wind",
            resourceName = "ambient_forest_wind",
        ),
        AmbientSoundTrack(
            id = TRACK_WARM_DRONE,
            displayName = "Warm Drone",
            resourceName = "ambient_warm_drone",
        ),
    )

    fun findAmbientTrack(id: String?): AmbientSoundTrack? =
        id?.let { key -> ambientTracks.firstOrNull { it.id == key } }

    fun bellSoundFor(cue: CueType): BellSound = cue.bellSound
}
