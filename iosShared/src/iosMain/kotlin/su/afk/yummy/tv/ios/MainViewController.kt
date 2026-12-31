package su.afk.yummy.tv.ios

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import su.afk.yummy.tv.core.model.settings.PlayerOrientationMode
import su.afk.yummy.tv.feature.player.ui.mobile.utils.IosPlayerWindowBridge

/** Точка входа для Xcode/SwiftUI (`UIViewControllerRepresentable`). */
@Suppress("ktlint:standard:function-naming", "FunctionNaming")
fun MainViewController(bridges: IosPlatformBridges = IosPlatformBridges.NoOp): UIViewController =
    ComposeUIViewController {
        IosApp(bridges = bridges)
    }

/**
 * Экспорт состояния окна плеера в Swift (`ContentView.swift`):
 * `orientationCode`: 0 = SYSTEM, 1 = SENSOR_LANDSCAPE, 2 = PORTRAIT.
 */
object IosPlayerWindowState {
    val isPlayerActive: Boolean get() = IosPlayerWindowBridge.isPlayerActive
    val hideSystemBars: Boolean get() = IosPlayerWindowBridge.hideSystemBars
    val orientationCode: Int
        get() = when (IosPlayerWindowBridge.orientationMode) {
            PlayerOrientationMode.SYSTEM -> 0
            PlayerOrientationMode.SENSOR_LANDSCAPE -> 1
            PlayerOrientationMode.PORTRAIT -> 2
        }

    fun setOnPolicyChanged(listener: (() -> Unit)?) {
        IosPlayerWindowBridge.onWindowPolicyChanged = listener
    }
}
