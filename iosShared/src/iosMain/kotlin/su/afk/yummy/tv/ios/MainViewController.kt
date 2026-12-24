package su.afk.yummy.tv.ios

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Точка входа для Xcode/SwiftUI (`UIViewControllerRepresentable`). */
fun MainViewController(): UIViewController = ComposeUIViewController {
    IosApp()
}
