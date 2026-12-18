package com.happypuppy.simplebreathe

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplebreathe.core.platform.ApplyPlatformThemeSideEffects
import com.happypuppy.simplebreathe.core.ui.theme.SimpleBreatheTheme
import com.happypuppy.simplebreathe.data.prefs.UserPreferencesStore
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import com.happypuppy.simplebreathe.domain.model.UserPreferences
import com.happypuppy.simplebreathe.feature.navigation.SimpleBreatheNavHost
import org.koin.compose.koinInject

@Composable
fun SimpleBreatheRoot() {
    val preferencesStore: UserPreferencesStore = koinInject()
    val prefs by preferencesStore.preferences
        .collectAsStateWithLifecycle(initialValue = UserPreferences())
    val darkTheme = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    ApplyPlatformThemeSideEffects(
        themeMode = prefs.themeMode,
        darkTheme = darkTheme,
    )

    SimpleBreatheTheme(themeMode = prefs.themeMode) {
        SimpleBreatheNavHost()
    }
}
