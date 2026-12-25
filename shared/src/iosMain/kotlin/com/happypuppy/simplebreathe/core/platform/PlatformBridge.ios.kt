package com.happypuppy.simplebreathe.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.happypuppy.simplebreathe.domain.model.ThemeMode
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.writeToURL
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual object PlatformInfo {
    actual val isIos: Boolean = true
}

class IosAppVersionProvider : AppVersionProvider {
    override val versionName: String
        get() = (NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String)
            ?.takeIf { it.isNotBlank() }
            ?: "1.1.0"

    override val fullVersion: String
        get() {
            val buildNumber = (NSBundle.mainBundle.infoDictionary?.get("CFBundleVersion") as? String)
                ?.takeIf { it.isNotBlank() }
                ?: "1"
            return "$versionName ($buildNumber)"
        }
}

class IosExternalLinkOpener : ExternalLinkOpener {
    override fun openUrl(url: String, onError: () -> Unit) {
        val nsUrl = NSURL.URLWithString(url)
        if (nsUrl == null) {
            onError()
            return
        }
        dispatch_async(dispatch_get_main_queue()) {
            UIApplication.sharedApplication.openURL(
                url = nsUrl,
                options = emptyMap<Any?, Any?>(),
                completionHandler = { opened ->
                    if (!opened) {
                        onError()
                    }
                },
            )
        }
    }
}

class IosStoreReviewOpener : StoreReviewOpener {
    override fun openStoreReview(onError: () -> Unit) {
        val activeScene = activeWindowScene()
        if (activeScene != null) {
            SKStoreReviewController.requestReviewInScene(activeScene)
        } else {
            onError()
        }
    }
}

private fun activeWindowScene(): UIWindowScene? =
    UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
        ?: UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .firstOrNull()

private fun topMostViewController(): UIViewController? {
    val window = activeWindowScene()?.windows
        ?.filterIsInstance<UIWindow>()
        ?.firstOrNull { it.isKeyWindow() }
        ?: activeWindowScene()?.windows?.filterIsInstance<UIWindow>()?.firstOrNull()
    var current = window?.rootViewController
    while (current?.presentedViewController != null) {
        current = current.presentedViewController
    }
    return current
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosDocumentPickerBridge(
    private val onExportResult: (Result<Unit>) -> Unit,
    private val onImportLoaded: (Result<String>) -> Unit,
) : NSObject(), UIDocumentPickerDelegateProtocol {

    private var activeMode: Mode? = null
    private var tempExportUrl: NSURL? = null

    private enum class Mode {
        EXPORT,
        IMPORT,
    }

    fun presentExport(suggestedFileName: String, jsonContent: String) {
        dispatch_async(dispatch_get_main_queue()) {
            val presenter = topMostViewController()
            if (presenter == null) {
                onExportResult(Result.failure(IllegalStateException("Unable to present document picker.")))
                return@dispatch_async
            }

            val safeName = suggestedFileName.ifBlank { "simple-breathe-backup.json" }
            val tempPath = NSTemporaryDirectory().trimEnd('/') + "/" + safeName
            val tempUrl = NSURL.fileURLWithPath(tempPath)
            val nsContent = NSString.create(string = jsonContent)
            val written = nsContent.writeToURL(
                url = tempUrl,
                atomically = true,
                encoding = NSUTF8StringEncoding,
                error = null,
            )
            if (!written) {
                onExportResult(Result.failure(IllegalStateException("Failed to prepare backup file.")))
                return@dispatch_async
            }

            tempExportUrl = tempUrl
            activeMode = Mode.EXPORT
            val picker = UIDocumentPickerViewController(
                forExportingURLs = listOf(tempUrl),
                asCopy = true,
            )
            picker.delegate = this
            presenter.presentViewController(picker, animated = true, completion = null)
        }
    }

    fun presentImport() {
        dispatch_async(dispatch_get_main_queue()) {
            val presenter = topMostViewController()
            if (presenter == null) {
                onImportLoaded(Result.failure(IllegalStateException("Unable to present document picker.")))
                return@dispatch_async
            }

            activeMode = Mode.IMPORT
            val picker = UIDocumentPickerViewController(
                forOpeningContentTypes = listOf(UTTypeJSON, UTTypePlainText),
                asCopy = true,
            )
            picker.allowsMultipleSelection = false
            picker.delegate = this
            presenter.presentViewController(picker, animated = true, completion = null)
        }
    }

    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        val mode = activeMode
        activeMode = null

        when (mode) {
            Mode.EXPORT -> {
                cleanupTempExport()
                onExportResult(Result.success(Unit))
            }
            Mode.IMPORT -> {
                val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                if (url == null) {
                    onImportLoaded(Result.failure(IllegalStateException("No backup file selected.")))
                    return
                }
                val accessed = url.startAccessingSecurityScopedResource()
                val readResult = runCatching {
                    NSString.stringWithContentsOfURL(
                        url = url,
                        encoding = NSUTF8StringEncoding,
                        error = null,
                    ) ?: error("Unable to read selected file.")
                }
                if (accessed) {
                    url.stopAccessingSecurityScopedResource()
                }
                onImportLoaded(readResult)
            }
            null -> Unit
        }
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        activeMode = null
        cleanupTempExport()
    }

    private fun cleanupTempExport() {
        tempExportUrl?.let { url ->
            runCatching { NSFileManager.defaultManager.removeItemAtURL(url, error = null) }
        }
        tempExportUrl = null
    }
}

@Composable
actual fun rememberBackupFilePicker(
    onExportResult: (Result<Unit>) -> Unit,
    onImportLoaded: (Result<String>) -> Unit,
): BackupFilePicker {
    val exportCallback by rememberUpdatedState(onExportResult)
    val importCallback by rememberUpdatedState(onImportLoaded)

    val bridge = remember {
        IosDocumentPickerBridge(
            onExportResult = { exportCallback(it) },
            onImportLoaded = { importCallback(it) },
        )
    }

    return remember(bridge) {
        object : BackupFilePicker {
            override fun launchExport(suggestedFileName: String, jsonContent: String) {
                bridge.presentExport(suggestedFileName, jsonContent)
            }

            override fun launchImport() {
                bridge.presentImport()
            }
        }
    }
}

@Composable
actual fun KeepScreenOnEffect(enabled: Boolean) {
    DisposableEffect(enabled) {
        dispatch_async(dispatch_get_main_queue()) {
            UIApplication.sharedApplication.idleTimerDisabled = enabled
        }
        onDispose {
            dispatch_async(dispatch_get_main_queue()) {
                UIApplication.sharedApplication.idleTimerDisabled = false
            }
        }
    }
}

@Composable
actual fun rememberReducedMotionEnabled(): Boolean = remember {
    UIAccessibilityIsReduceMotionEnabled()
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // iOS uses visible in-screen navigation controls rather than a hardware back button.
}

@Composable
actual fun ApplyPlatformThemeSideEffects(
    themeMode: ThemeMode,
    darkTheme: Boolean,
) {
    LaunchedEffect(themeMode) {
        val style = when (themeMode) {
            ThemeMode.LIGHT -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            ThemeMode.DARK -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
            ThemeMode.SYSTEM -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
        }
        UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .flatMap { it.windows.filterIsInstance<UIWindow>() }
            .forEach { window ->
                window.overrideUserInterfaceStyle = style
            }
    }
}

@Composable
actual fun RequestNotificationPermissionEffect(shouldRequest: Boolean) = Unit

@Composable
actual fun ForceLightSystemBarsEffect() = Unit
