package com.happypuppy.simplebreathe.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.happypuppy.simplebreathe.BuildConfig
import com.happypuppy.simplebreathe.core.audio.AmbientSoundPlayer
import com.happypuppy.simplebreathe.core.audio.AndroidAmbientSoundPlayer
import com.happypuppy.simplebreathe.core.audio.AndroidAudioCuePlayer
import com.happypuppy.simplebreathe.core.audio.AndroidAudioFocusManager
import com.happypuppy.simplebreathe.core.audio.AndroidPlaybackSessionController
import com.happypuppy.simplebreathe.core.audio.AudioCuePlayer
import com.happypuppy.simplebreathe.core.audio.AudioFocusManager
import com.happypuppy.simplebreathe.core.audio.PlaybackSessionController
import com.happypuppy.simplebreathe.core.haptics.AndroidHapticsController
import com.happypuppy.simplebreathe.core.haptics.HapticsController
import com.happypuppy.simplebreathe.core.platform.AndroidExternalLinkOpener
import com.happypuppy.simplebreathe.core.platform.AndroidStoreReviewOpener
import com.happypuppy.simplebreathe.core.platform.AppVersionProvider
import com.happypuppy.simplebreathe.core.platform.ExternalLinkOpener
import com.happypuppy.simplebreathe.core.platform.StoreReviewOpener
import com.happypuppy.simplebreathe.data.local.BreatheDatabase
import com.happypuppy.simplebreathe.data.local.createAndroidBreatheDatabase
import com.happypuppy.simplebreathe.data.prefs.createAndroidBreatheDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module

val androidPlatformModule = module {
    single<BreatheDatabase> { createAndroidBreatheDatabase(androidContext()) }
    single<DataStore<Preferences>> { createAndroidBreatheDataStore(androidContext()) }
    single<AudioCuePlayer> { AndroidAudioCuePlayer(androidContext()) }
    single { AndroidAmbientSoundPlayer(androidContext()) } bind AmbientSoundPlayer::class
    single<AudioFocusManager> { AndroidAudioFocusManager(androidContext()) }
    single<PlaybackSessionController> { AndroidPlaybackSessionController(androidContext()) }
    single<HapticsController> { AndroidHapticsController(androidContext()) }
    single<AppVersionProvider> {
        object : AppVersionProvider {
            override val versionName: String = BuildConfig.VERSION_NAME
            override val fullVersion: String = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        }
    }
    single<ExternalLinkOpener> { AndroidExternalLinkOpener(androidContext()) }
    single<StoreReviewOpener> { AndroidStoreReviewOpener(androidContext()) }
}

val appModules = listOf(
    sharedModule,
    androidPlatformModule,
)
