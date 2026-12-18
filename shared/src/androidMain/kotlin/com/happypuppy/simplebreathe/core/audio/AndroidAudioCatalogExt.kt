package com.happypuppy.simplebreathe.core.audio

import androidx.annotation.RawRes
import com.happypuppy.simplebreathe.shared.R

@get:RawRes
val BellSound.rawResId: Int
    get() = when (this) {
        BellSound.INHALE -> R.raw.cue_inhale
        BellSound.EXHALE -> R.raw.cue_exhale
        BellSound.NEUTRAL -> R.raw.cue_bell
        BellSound.COMPLETION -> R.raw.cue_end_bell
    }

@get:RawRes
val AmbientSoundTrack.rawResId: Int
    get() = when (id) {
        AudioCatalog.TRACK_SOFT_RAIN -> R.raw.ambient_soft_rain
        AudioCatalog.TRACK_OCEAN_WAVES -> R.raw.ambient_ocean_waves
        AudioCatalog.TRACK_FOREST_WIND -> R.raw.ambient_forest_wind
        AudioCatalog.TRACK_WARM_DRONE -> R.raw.ambient_warm_drone
        else -> R.raw.ambient_soft_rain
    }
