package com.happypuppy.simplebreathe.core.platform

import androidx.compose.runtime.Composable
import com.happypuppy.simplebreathe.domain.model.ThemeMode

expect object PlatformInfo {
    val isIos: Boolean
}

interface AppVersionProvider {
    val versionName: String
    val fullVersion: String
        get() = versionName
}

interface StoreReviewOpener {
    fun openStoreReview(onError: () -> Unit)
}

interface ExternalLinkOpener {
    fun openUrl(url: String, onError: () -> Unit)
}

interface BackupFilePicker {
    fun launchExport(suggestedFileName: String, jsonContent: String)
    fun launchImport()
}

@Composable
expect fun rememberBackupFilePicker(
    onExportResult: (Result<Unit>) -> Unit,
    onImportLoaded: (Result<String>) -> Unit,
): BackupFilePicker

@Composable
expect fun KeepScreenOnEffect(enabled: Boolean)

@Composable
expect fun rememberReducedMotionEnabled(): Boolean

@Composable
expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)

@Composable
expect fun ApplyPlatformThemeSideEffects(
    themeMode: ThemeMode,
    darkTheme: Boolean,
)

@Composable
expect fun RequestNotificationPermissionEffect(shouldRequest: Boolean)

@Composable
expect fun ForceLightSystemBarsEffect()
