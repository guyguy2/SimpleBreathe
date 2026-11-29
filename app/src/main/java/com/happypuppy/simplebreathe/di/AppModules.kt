package com.happypuppy.simplebreathe.di

import com.happypuppy.simplebreathe.core.audio.AmbientSoundPlayer
import com.happypuppy.simplebreathe.core.audio.AudioCuePlayer
import com.happypuppy.simplebreathe.core.audio.AudioFocusManager
import com.happypuppy.simplebreathe.core.audio.BreathingServiceBridge
import com.happypuppy.simplebreathe.core.haptics.HapticsController
import com.happypuppy.simplebreathe.core.time.MonotonicClock
import com.happypuppy.simplebreathe.core.time.SystemMonotonicClock
import com.happypuppy.simplebreathe.data.backup.BackupManager
import com.happypuppy.simplebreathe.data.local.BreatheDatabase
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesRepository
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesStore
import com.happypuppy.simplebreathe.data.repository.ExerciseRepository
import com.happypuppy.simplebreathe.data.repository.ProgressRepository
import com.happypuppy.simplebreathe.domain.usecase.AggregateProgressUseCase
import com.happypuppy.simplebreathe.domain.usecase.CalculateStreakUseCase
import com.happypuppy.simplebreathe.feature.editor.CustomExerciseEditorViewModel
import com.happypuppy.simplebreathe.feature.home.ExercisesViewModel
import com.happypuppy.simplebreathe.feature.progress.ProgressViewModel
import com.happypuppy.simplebreathe.feature.session.BreathingSessionViewModel
import com.happypuppy.simplebreathe.feature.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val dataModule = module {
    single { BreatheDatabase.create(androidContext()) }
    single { get<BreatheDatabase>().exerciseDao() }
    single { get<BreatheDatabase>().sessionRecordDao() }
    single<UserPreferencesStore> { UserPreferencesRepository(androidContext()) }
    single { ExerciseRepository(get()) }
    single { ProgressRepository(get()) }
    single { BackupManager(get(), get()) }
}

val domainModule = module {
    single<MonotonicClock> { SystemMonotonicClock() }
    factory { CalculateStreakUseCase() }
    factory { AggregateProgressUseCase() }
}

val coreModule = module {
    single { AudioCuePlayer(androidContext()) }
    single { AmbientSoundPlayer(androidContext()) }
    single { AudioFocusManager(androidContext()) }
    single { BreathingServiceBridge() }
    single { HapticsController(androidContext()) }
}

val viewModelModule = module {
    viewModel { ExercisesViewModel(get()) }
    viewModel { CustomExerciseEditorViewModel(get()) }
    viewModel {
        BreathingSessionViewModel(
            appContext = androidContext(),
            clock = get(),
            exerciseRepository = get(),
            progressRepository = get(),
            preferencesStore = get(),
            audioCuePlayer = get(),
            ambientSoundPlayer = get(),
            audioFocusManager = get(),
            serviceBridge = get(),
            hapticsController = get(),
        )
    }
    viewModel { ProgressViewModel(get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get()) }
}

val appModules = listOf(
    dataModule,
    domainModule,
    coreModule,
    viewModelModule,
)
