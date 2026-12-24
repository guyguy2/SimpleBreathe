package com.happypuppy.simplebreathe.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.happypuppy.simplebreathe.core.audio.AmbientSoundPlayer
import com.happypuppy.simplebreathe.core.audio.AudioCuePlayer
import com.happypuppy.simplebreathe.core.audio.AudioFocusManager
import com.happypuppy.simplebreathe.core.audio.IosAmbientSoundPlayer
import com.happypuppy.simplebreathe.core.audio.IosAudioCuePlayer
import com.happypuppy.simplebreathe.core.audio.IosAudioFocusManager
import com.happypuppy.simplebreathe.core.audio.IosPlaybackSessionController
import com.happypuppy.simplebreathe.core.audio.PlaybackSessionController
import com.happypuppy.simplebreathe.core.haptics.HapticsController
import com.happypuppy.simplebreathe.core.haptics.IosHapticsController
import com.happypuppy.simplebreathe.core.platform.AppVersionProvider
import com.happypuppy.simplebreathe.core.platform.ExternalLinkOpener
import com.happypuppy.simplebreathe.core.platform.IosAppVersionProvider
import com.happypuppy.simplebreathe.core.platform.IosExternalLinkOpener
import com.happypuppy.simplebreathe.core.platform.IosStoreReviewOpener
import com.happypuppy.simplebreathe.core.platform.StoreReviewOpener
import com.happypuppy.simplebreathe.data.local.BreatheDatabase
import com.happypuppy.simplebreathe.data.local.getIosDatabaseBuilder
import com.happypuppy.simplebreathe.data.prefs.createIosDataStore
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val iosModule = module {
    includes(sharedModule)

    single<BreatheDatabase> { getIosDatabaseBuilder().build() }
    single<DataStore<Preferences>> { createIosDataStore() }
    single<AudioCuePlayer> { IosAudioCuePlayer() }
    single<AmbientSoundPlayer> { IosAmbientSoundPlayer() }
    single<AudioFocusManager> { IosAudioFocusManager() }
    single<PlaybackSessionController> { IosPlaybackSessionController(get()) }
    single<HapticsController> { IosHapticsController() }
    single<AppVersionProvider> { IosAppVersionProvider() }
    single<ExternalLinkOpener> { IosExternalLinkOpener() }
    single<StoreReviewOpener> { IosStoreReviewOpener() }
}

fun initIosKoin() {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin {
            modules(iosModule)
        }
    }
}
