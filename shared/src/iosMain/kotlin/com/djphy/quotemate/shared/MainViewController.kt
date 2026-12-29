package com.djphy.quotemate.shared

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Called from Swift: `MainViewControllerKt.startApp()` once, then `MainViewControllerKt.mainViewController()`. */
fun startApp() = initKoin()

fun mainViewController(): UIViewController = ComposeUIViewController { App() }
