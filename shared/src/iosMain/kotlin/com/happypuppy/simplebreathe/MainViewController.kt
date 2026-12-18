package com.happypuppy.simplebreathe

import androidx.compose.ui.window.ComposeUIViewController
import com.happypuppy.simplebreathe.di.initIosKoin
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    initIosKoin()
    return ComposeUIViewController {
        SimpleBreatheRoot()
    }
}
